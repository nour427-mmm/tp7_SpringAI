package com.example.historique.controller;

import com.example.historique.client.CalculGrpcClient;
import com.example.historique.config.HistoriqueParams;
import com.example.historique.model.Operation;
import com.example.historique.service.OperationService;
import com.exemple.calcul.grpc.CalculReponse;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/operations")
public class OperationController {

    private static final List<String> OPERATEURS = List.of("somme", "soustraction", "produit", "division");

    private final OperationService operationService;
    private final CalculGrpcClient calculGrpcClient;
    private final HistoriqueParams params;

    public OperationController(OperationService operationService, CalculGrpcClient calculGrpcClient, HistoriqueParams params) {
        this.operationService = operationService;
        this.calculGrpcClient = calculGrpcClient;
        this.params = params;
    }

    private ResponseEntity<Object> calculer(Operation op) {
        if (op.getOperateur() == null || !OPERATEURS.contains(op.getOperateur())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Operateur inconnu : " + op.getOperateur()));
        }
        try {
            CalculReponse reponse = calculGrpcClient.calculer(op.getOperateur(), op.getA(), op.getB());
            op.setResultat(reponse.getResultat());
            return null;
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.INVALID_ARGUMENT) {
                return ResponseEntity.badRequest()
                        .body(Map.of("erreur", e.getStatus().getDescription()));
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("erreur", "calcul-service injoignable (gRPC " + e.getStatus().getCode() + ")"));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("erreur", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<Object> creer(@RequestBody Operation op) {
        if (operationService.lister().size() >= params.getMaxOperations()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("erreur", "Historique plein : "
                            + params.getMaxOperations() + " operations au maximum"));
        }

        ResponseEntity<Object> erreur = calculer(op);
        if (erreur != null) return erreur;

        Operation sauvegardee = operationService.ajouter(op);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(sauvegardee.getId())
                .toUri();

        return ResponseEntity.created(location).body(sauvegardee);
    }

    @GetMapping
    public List<Operation> lister() {
        return operationService.lister();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Operation> lire(@PathVariable("id") int id) {
        Operation op = operationService.lire(id);
        if (op == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(op);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> modifier(@PathVariable("id") int id, @RequestBody Operation op) {
        if (!operationService.existe(id)) {
            return ResponseEntity.notFound().build();
        }

        ResponseEntity<Object> erreur = calculer(op);
        if (erreur != null) return erreur;

        operationService.remplacer(id, op);
        return ResponseEntity.ok(op);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable("id") int id) {
        Operation supprimee = operationService.supprimer(id);
        if (supprimee == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
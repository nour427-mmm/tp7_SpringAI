package com.exemple.calcul.controller;

import com.exemple.calcul.model.Resultat;
import com.exemple.calcul.service.Calculatrice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/calcul")
@RefreshScope
public class CalculController {

    @Value("${server.port}")
    private int port;

    @Value("${calcul.max-operande}")
    private int maxOperande;

    private final Calculatrice calculService;

    public CalculController(Calculatrice calculService) {
        this.calculService = calculService;
    }

    private void verifierLimite(int a, int b) {
        if (Math.abs(a) > maxOperande || Math.abs(b) > maxOperande) {
            throw new IllegalArgumentException("operande hors limite (max " + maxOperande + ")");
        }
    }

    @GetMapping("/somme")
    public int somme(@RequestParam("a") int a, @RequestParam("b") int b) {
        verifierLimite(a, b);
        System.out.println("[calcul-service:" + port + "] somme " + a + "+" + b);
        return calculService.somme(a, b);
    }

    @GetMapping("/soustraction")
    public int soustraction(@RequestParam("a") int a, @RequestParam("b") int b) {
        verifierLimite(a, b);
        System.out.println("[calcul-service:" + port + "] soustraction " + a + "-" + b);
        return calculService.soustraction(a, b);
    }

    @GetMapping("/produit")
    public int produit(@RequestParam("a") int a, @RequestParam("b") int b) {
        verifierLimite(a, b);
        System.out.println("[calcul-service:" + port + "] produit " + a + "*" + b);
        return calculService.produit(a, b);
    }

    @GetMapping("/division")
    public double division(@RequestParam("a") int a, @RequestParam("b") int b) {
        verifierLimite(a, b);
        System.out.println("[calcul-service:" + port + "] division " + a + "/" + b);
        if (b == 0) {
            throw new IllegalArgumentException("Division par 0 impossible");
        }
        return calculService.division(a, b);
    }

    @GetMapping("/somme/detail")
    public Resultat sommeDetail(@RequestParam("a") int a, @RequestParam("b") int b) {
        verifierLimite(a, b);
        System.out.println("[calcul-service:" + port + "] sommeDetail " + a + "+" + b);
        return new Resultat("somme", a, b, calculService.somme(a, b));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> gererErreurCalcul(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body("Erreur : " + ex.getMessage());
    }
}
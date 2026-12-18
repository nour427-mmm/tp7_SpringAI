package com.example.historique.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
public class Operation {
    private int id;
    private String operateur;
    private int a;
    private int b;
    private double resultat;
}
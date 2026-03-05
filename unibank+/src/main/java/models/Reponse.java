package models;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Reponse {

    private final SimpleIntegerProperty id = new SimpleIntegerProperty();
    private final SimpleIntegerProperty idReclamation = new SimpleIntegerProperty();
    private final SimpleStringProperty contenu = new SimpleStringProperty();
    private final SimpleStringProperty dateReponse = new SimpleStringProperty();
    private final SimpleStringProperty auteur = new SimpleStringProperty();

    // ===== Constructeur vide =====
    public Reponse() {}

    // ===== Constructeur pour INSERT =====
    public Reponse(int idReclamation, String contenu, String auteur) {
        this.idReclamation.set(idReclamation);
        this.contenu.set(contenu);
        this.auteur.set(auteur);
    }

    // ===== Constructeur complet =====
    public Reponse(int id, int idReclamation, String contenu, String dateReponse, String auteur) {
        this.id.set(id);
        this.idReclamation.set(idReclamation);
        this.contenu.set(contenu);
        this.dateReponse.set(dateReponse);
        this.auteur.set(auteur);
    }

    // ===== Getters =====
    public int getId() {
        return id.get(); // Retourne bien un int
    }


    public int getIdReclamation() {
        return idReclamation.get();
    }

    public String getContenu() {
        return contenu.get();
    }

    public String getDateReponse() {
        return dateReponse.get();
    }

    public String getAuteur() {
        return auteur.get();
    }

    // ===== Properties (OBLIGATOIRE pour TableView) =====
    public StringProperty contenuProperty() {
        return contenu;
    }

    public StringProperty dateReponseProperty() {
        return dateReponse;
    }

    public StringProperty auteurProperty() {
        return auteur;
    }

    // ===== Setters =====
    public void setId(int id) {
        this.id.set(id);
    }

    public void setIdReclamation(int idReclamation) {
        this.idReclamation.set(idReclamation);
    }

    public void setContenu(String contenu) {
        this.contenu.set(contenu);
    }

    public void setDateReponse(String dateReponse) {
        this.dateReponse.set(dateReponse);
    }

    public void setAuteur(String auteur) {
        this.auteur.set(auteur);
    }
}

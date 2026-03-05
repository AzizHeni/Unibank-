package controllers.client;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Utilisateur;
import services.auth.ChatbotService;
import services.auth.EmailService;
import controllers.client.ClientCarteController;
import services.compte.CompteService;
import services.compte.TransactionService;
import services.credit.ContratService;
import services.credit.CreditService;
import services.user.UtilisateurService;
import utils.SessionManager;
import utils.ValidationUtils;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ClientDashboardController {

    @FXML private Label avatarLabel;
    @FXML private Label balanceLabel;
    @FXML private Label incomeLabel;
    @FXML private Label expenseLabel;
    @FXML private Label transferCountLabel;
    @FXML private Label withdrawCountLabel;
    @FXML private Label depositCountLabel;
    @FXML private VBox transactionsContainer;
    @FXML private StackPane contentStack;
    @FXML private VBox homeView;
    @FXML private VBox profileView;
    @FXML private VBox accountView;
    @FXML private VBox creditView;
    @FXML private VBox transactionsView;
    @FXML private VBox cardView;
    @FXML private VBox mapView;
    @FXML private Button btnHome;
    @FXML private Button btnAccount;
    @FXML private Button btnCredit;
    @FXML private Button btnTransactions;
    @FXML private Button btnCard;
    @FXML private Button btnMap;
    @FXML private Button btnProfile;
    @FXML private Label profileAvatarLabel;
    @FXML private Label profileNameLabel;
    @FXML private Label profileEmailHeaderLabel;
    @FXML private Label memberSinceLabel;
    @FXML private Label profileAccountTypeLabel;
    @FXML private Label profileFirstNameLabel;
    @FXML private Label profileLastNameLabel;
    @FXML private Label profileCinLabel;
    @FXML private Label profileEmailLabel;
    @FXML private Label profilePhoneLabel;
    @FXML private Label profileAddressLabel;
    @FXML private Label profileAccountNumberLabel;
    @FXML private Label profileBankAccountTypeLabel;
    @FXML private Label profileRibLabel;

    @FXML private ClientCreditController creditViewController;
    @FXML private ClientCompteController accountViewController;
    @FXML private ClientTransactionController transactionsViewController;
    @FXML private ClientCarteController cardViewController;

    private Utilisateur currentUser;
    private UtilisateurService utilisateurService;
    private EmailService emailService;
    private CreditService creditService;

    // chatbot state
    private VBox chatPanel;
    private VBox chatMessages;
    private TextField chatInput;
    private Button chatFab;
    private boolean chatOpen = false;
    private boolean isRecording = false;
    private boolean mapLoaded = false;
    private WebView mapWebView;
    private TargetDataLine audioLine;
    private ByteArrayOutputStream audioBuffer;
    private Process currentTtsProcess;
    private Button currentTtsButton;
    private ContratService contratService;
    private CompteService compteService;
    private TransactionService transactionService;

    private final String activeNavStyle = "-fx-background-color: #eef2ff; -fx-text-fill: #2259d6; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 18; -fx-background-radius: 8; -fx-cursor: hand;";
    private final String inactiveNavStyle = "-fx-background-color: transparent; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-padding: 10 18; -fx-background-radius: 8; -fx-cursor: hand;";

    @FXML
    public void initialize() {
        currentUser = SessionManager.getInstance().getCurrentUser();
        utilisateurService = new UtilisateurService();
        emailService = new EmailService();
        creditService = new CreditService();
        contratService = new ContratService();
        compteService = new CompteService();
        transactionService = new TransactionService();
        if (currentUser == null) {
            navigateToLogin(null);
            return;
        }
        setupUI();

        creditViewController.initData(currentUser, creditService, contratService);
        accountViewController.initData(currentUser, compteService, transactionService);
        transactionsViewController.initData(currentUser, compteService, transactionService, this::loadDashboardData);
        if (cardViewController != null) { cardViewController.initData(currentUser); }

        loadDashboardData();
        setupChatbot();
        preInitMapWebView();
    }

    private void preInitMapWebView() {
        Platform.runLater(() -> {
            mapWebView = new WebView();
            mapWebView.getEngine().setJavaScriptEnabled(true);
            VBox.setVgrow(mapWebView, Priority.ALWAYS);
        });
    }

    private void setupUI() {
        String initials = getInitials();
        avatarLabel.setText(initials);
        profileAvatarLabel.setText(initials);
        String fullName = (currentUser.getPrenom() != null ? currentUser.getPrenom() : "") + " " + 
                         (currentUser.getNom() != null ? currentUser.getNom() : "");
        profileNameLabel.setText(fullName.trim());
        profileEmailHeaderLabel.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "");
        profileFirstNameLabel.setText(currentUser.getPrenom() != null ? currentUser.getPrenom() : "Non renseigné");
        profileLastNameLabel.setText(currentUser.getNom() != null ? currentUser.getNom() : "Non renseigné");
        profileCinLabel.setText(currentUser.getCin() != null ? currentUser.getCin() : "Non renseigné");
        profileEmailLabel.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "Non renseigné");
        profilePhoneLabel.setText(currentUser.getTelephone() != null ? currentUser.getTelephone() : "Non renseigné");
        profileAddressLabel.setText(currentUser.getAdresse() != null ? currentUser.getAdresse() : "Non renseigné");
        if (currentUser.getDateCreation() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);
            String date = currentUser.getDateCreation().format(formatter);
            memberSinceLabel.setText(date.substring(0, 1).toUpperCase() + date.substring(1));
        } else {
            memberSinceLabel.setText("Récemment");
        }
        String accountType = currentUser.getSelectedOffer() != null
            ? (currentUser.getSelectedOffer().equals("COURANT") ? "Compte Courant" : "Compte Épargne")
            : "Non défini";
        profileAccountTypeLabel.setText(accountType);
        profileBankAccountTypeLabel.setText(accountType);

        new Thread(() -> {
            try {
                models.Compte compteProfile = compteService.getCompteByUserId(currentUser.getIdUtilisateur());
                Platform.runLater(() -> {
                    if (compteProfile != null) {
                        profileAccountNumberLabel.setText(compteProfile.getNumeroCompte());
                        String num = compteProfile.getNumeroCompte();
                        profileRibLabel.setText("TN59 " + num + " 000");
                    } else {
                        profileAccountNumberLabel.setText("Non attribue");
                        profileRibLabel.setText("Non attribue");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    profileAccountNumberLabel.setText("Erreur");
                    profileRibLabel.setText("Erreur");
                });
            }
        }).start();
    }

    private String getInitials() {
        String initials = "";
        if (currentUser.getPrenom() != null && !currentUser.getPrenom().isEmpty()) {
            initials += currentUser.getPrenom().charAt(0);
        }
        if (currentUser.getNom() != null && !currentUser.getNom().isEmpty()) {
            initials += currentUser.getNom().charAt(0);
        }
        return initials.toUpperCase();
    }

    private void loadDashboardData() {
        new Thread(() -> {
            try {
                models.Compte compte = compteService.getCompteByUserId(currentUser.getIdUtilisateur());
                if (compte == null) {
                    Platform.runLater(() -> {
                        balanceLabel.setText("0.00 DT");
                        incomeLabel.setText("0.00 DT");
                        expenseLabel.setText("0.00 DT");
                        transferCountLabel.setText("0");
                        withdrawCountLabel.setText("0");
                        depositCountLabel.setText("0");
                    });
                    return;
                }
                double entrees = transactionService.getDepotsByCompte(compte.getIdCompte());
                double sorties = transactionService.getRetraitsByCompte(compte.getIdCompte());
                int virements = transactionService.getTransactionCountByCompteAndType(compte.getIdCompte(), models.TransactionType.VIREMENT);
                int retraits = transactionService.getTransactionCountByCompteAndType(compte.getIdCompte(), models.TransactionType.RETRAIT);
                int depots = transactionService.getTransactionCountByCompteAndType(compte.getIdCompte(), models.TransactionType.DEPOT);
                List<models.TransactionBancaire> recent = transactionService.getTransactionsByCompteId(compte.getIdCompte());
                double solde = compte.getSolde();
                Platform.runLater(() -> {
                    balanceLabel.setText(String.format("%.2f DT", solde));
                    incomeLabel.setText(String.format("%.2f DT", entrees));
                    expenseLabel.setText(String.format("%.2f DT", sorties));
                    transferCountLabel.setText(String.valueOf(virements));
                    withdrawCountLabel.setText(String.valueOf(retraits));
                    depositCountLabel.setText(String.valueOf(depots));
                    displayRecentTransactions(recent, compte);
                });
            } catch (Exception e) {
                Platform.runLater(() -> balanceLabel.setText("Erreur"));
            }
        }).start();
    }

    private void displayRecentTransactions(List<models.TransactionBancaire> transactions, models.Compte compte) {
        transactionsContainer.getChildren().clear();
        if (transactions.isEmpty()) {
            javafx.scene.layout.VBox emptyBox = new javafx.scene.layout.VBox(15);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setStyle("-fx-padding: 40;");
            Label emptyIcon = new Label("📥");
            emptyIcon.setStyle("-fx-font-size: 45px;");
            Label emptyText = new Label("Aucune transaction r\u00e9cente");
            emptyText.setStyle("-fx-font-size: 15px; -fx-text-fill: #94a3b8;");
            emptyBox.getChildren().addAll(emptyIcon, emptyText);
            transactionsContainer.getChildren().add(emptyBox);
            return;
        }
        int limit = Math.min(transactions.size(), 5);
        for (int i = 0; i < limit; i++) {
            models.TransactionBancaire t = transactions.get(i);
            boolean isIncoming = t.getType() == models.TransactionType.VIREMENT
                    && t.getIdCompteDestination() != null
                    && t.getIdCompteDestination() == compte.getIdCompte();
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 12; -fx-background-color: #f8fafc; -fx-background-radius: 8;");
            String icon = (t.getType() == models.TransactionType.DEPOT || isIncoming) ? "\u2193" : "\u2191";
            String color = (t.getType() == models.TransactionType.DEPOT || isIncoming) ? "#16a34a" : "#dc2626";
            String sign = (t.getType() == models.TransactionType.DEPOT || isIncoming) ? "+" : "-";
            Label iconLabel = new Label(icon);
            iconLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: " + color + "; -fx-font-weight: bold;");
            javafx.scene.layout.VBox info = new javafx.scene.layout.VBox(2);
            Label descLabel = new Label(t.getDescription() != null ? t.getDescription() : t.getType().name());
            descLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 500; -fx-text-fill: #1e293b;");
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            Label dateLabel = new Label(t.getDateCreation().format(fmt));
            dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
            info.getChildren().addAll(descLabel, dateLabel);
            javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
            HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
            Label montant = new Label(sign + String.format("%.2f DT", t.getMontant()));
            montant.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
            row.getChildren().addAll(iconLabel, info, spacer, montant);
            transactionsContainer.getChildren().add(row);
        }
    }

    private void showView(VBox viewToShow) {
        homeView.setVisible(false);
        homeView.setManaged(false);
        profileView.setVisible(false);
        profileView.setManaged(false);
        accountView.setVisible(false);
        accountView.setManaged(false);
        creditView.setVisible(false);
        creditView.setManaged(false);
        transactionsView.setVisible(false);
        transactionsView.setManaged(false);
        cardView.setVisible(false);
        cardView.setManaged(false);
        mapView.setVisible(false);
        mapView.setManaged(false);
        reclamationView.setVisible(false);  // Ajouté
        reclamationView.setManaged(false);   // Ajouté
        viewToShow.setVisible(true);
        viewToShow.setManaged(true);
    }

    private void setActiveButton(Button activeBtn) {
        btnHome.setStyle(inactiveNavStyle);
        btnAccount.setStyle(inactiveNavStyle);
        btnCredit.setStyle(inactiveNavStyle);
        btnTransactions.setStyle(inactiveNavStyle);
        btnCard.setStyle(inactiveNavStyle);
        btnMap.setStyle(inactiveNavStyle);
        btnReclamation.setStyle(inactiveNavStyle);

        if (activeBtn != null) {
            activeBtn.setStyle(activeNavStyle);
        }
    }

    @FXML
    public void showHome(ActionEvent event) {
        showView(homeView);
        setActiveButton(btnHome);
        loadDashboardData();
    }

    @FXML
    public void showAccount(ActionEvent event) {
        showView(accountView);
        setActiveButton(btnAccount);
        accountViewController.loadCompteData();
    }

    @FXML
    public void showCredit(ActionEvent event) {
        showView(creditView);
        setActiveButton(btnCredit);
        creditViewController.loadMyCredits();
    }

    @FXML
    public void showTransactions(ActionEvent event) {
        showView(transactionsView);
        setActiveButton(btnTransactions);
        transactionsViewController.loadTransactions();
    }

    @FXML
    public void showCard(ActionEvent event) {
        showView(cardView);
        setActiveButton(btnCard);
    }

    @FXML
    public void showMap(ActionEvent event) {
        showView(mapView);
        setActiveButton(btnMap);
        if (!mapLoaded) {
            loadMapView();
            mapLoaded = true;
        }
    }

    private void loadMapView() {
        mapView.getChildren().clear();

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setMaxSize(60, 60);
        Label loadingLabel = new Label("Chargement de la carte...");
        loadingLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #64748b;");
        VBox loadingBox = new VBox(12, spinner, loadingLabel);
        loadingBox.setAlignment(Pos.CENTER);
        VBox.setVgrow(loadingBox, Priority.ALWAYS);
        mapView.getChildren().add(loadingBox);

        if (mapWebView == null) {
            mapWebView = new WebView();
            VBox.setVgrow(mapWebView, Priority.ALWAYS);
        }
        WebEngine engine = mapWebView.getEngine();
        engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == javafx.concurrent.Worker.State.SUCCEEDED) {
                mapView.getChildren().clear();
                mapView.getChildren().add(mapWebView);
            }
        });

        double userLat = 36.8065;
        double userLng = 10.1815;

        double[][] branches = {
            {userLat + 0.015, userLng - 0.020, 1},
            {userLat - 0.012, userLng + 0.025, 2},
            {userLat + 0.008, userLng + 0.040, 3}
        };

        String html = "<!DOCTYPE html>\n<html><head>\n"
            + "<meta charset='utf-8'/>\n"
            + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>\n"
            + "<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css'/>\n"
            + "<script src='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js'></script>\n"
            + "<style>\n"
            + "  body{margin:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif}\n"
            + "  #map{width:100%;height:100vh}\n"
            + "  .info-panel{position:absolute;top:15px;right:15px;z-index:1000;background:white;padding:18px 22px;border-radius:14px;box-shadow:0 4px 20px rgba(0,0,0,0.12);max-width:300px;font-size:13px}\n"
            + "  .info-panel h3{margin:0 0 10px;color:#1e293b;font-size:16px}\n"
            + "  .branch-item{padding:10px 0;border-bottom:1px solid #f1f5f9}\n"
            + "  .branch-item:last-child{border:none}\n"
            + "  .branch-name{font-weight:700;color:#2259d6;font-size:14px}\n"
            + "  .branch-addr{color:#64748b;font-size:12px;margin-top:2px}\n"
            + "  .branch-dist{color:#1e293b;font-weight:600;font-size:12px;margin-top:4px}\n"
            + "  .closest-badge{background:#dcfce7;color:#16a34a;padding:2px 8px;border-radius:10px;font-size:11px;font-weight:600;margin-left:6px}\n"
            + "  .route-btn{background:linear-gradient(135deg,#2259d6,#2c83fe);color:white;border:none;padding:8px 14px;border-radius:8px;cursor:pointer;font-size:12px;font-weight:600;margin-top:6px;width:100%}\n"
            + "  .route-btn:hover{opacity:0.9}\n"
            + "  .route-btn.active{background:linear-gradient(135deg,#dc2626,#ef4444)}\n"
            + "  .leaflet-popup-content{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif}\n"
            + "  .popup-title{font-size:15px;font-weight:700;color:#2259d6;margin-bottom:6px}\n"
            + "  .popup-info{font-size:12px;color:#475569;line-height:1.5}\n"
            + "  .popup-time{font-size:13px;font-weight:600;color:#1e293b;margin-top:6px}\n"
            + "</style></head><body>\n"
            + "<div id='map'></div>\n"
            + "<div class='info-panel' id='panel'>\n"
            + "  <h3>&#127974; Agences UniBank+</h3>\n"
            + "  <div id='branch-list'></div>\n"
            + "</div>\n"
            + "<script>\n"
            + "var userLat=" + userLat + ",userLng=" + userLng + ";\n"
            + "var map=L.map('map',{zoomAnimation:false,fadeAnimation:false,markerZoomAnimation:false}).setView([userLat,userLng],14);\n"
            + "L.tileLayer('https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png',{attribution:'CartoDB',maxZoom:17,subdomains:'abcd'}).addTo(map);\n"
            + "\n"
            + "var userIcon=L.divIcon({html:'<div style=\"background:#2259d6;width:18px;height:18px;border-radius:50%;border:3px solid white;box-shadow:0 2px 8px rgba(34,89,214,0.5);\"></div>',iconSize:[24,24],iconAnchor:[12,12],className:''});\n"
            + "var userMarker=L.marker([userLat,userLng],{icon:userIcon}).addTo(map).bindPopup('<div class=\"popup-title\">&#128205; Votre position</div><div class=\"popup-info\">Vous etes ici</div>');\n"
            + "L.circle([userLat,userLng],{radius:200,color:'#2259d6',fillColor:'#2259d680',fillOpacity:0.15,weight:2}).addTo(map);\n"
            + "\n"
            + "var branches=[\n"
            + "  {name:'UniBank+ Centre-Ville',addr:'15 Avenue Habib Bourguiba, Tunis',phone:'+216 71 123 456',hours:'Lun-Ven: 8h30-16h30',lat:" + branches[0][0] + ",lng:" + branches[0][1] + "},\n"
            + "  {name:'UniBank+ Lac',addr:'Centre Urbain Nord, Les Berges du Lac',phone:'+216 71 789 012',hours:'Lun-Ven: 8h00-17h00',lat:" + branches[1][0] + ",lng:" + branches[1][1] + "},\n"
            + "  {name:'UniBank+ La Marsa',addr:'42 Rue du Maroc, La Marsa',phone:'+216 71 345 678',hours:'Lun-Sam: 8h30-15h30',lat:" + branches[2][0] + ",lng:" + branches[2][1] + "}\n"
            + "];\n"
            + "\n"
            + "function haversine(a,b){var R=6371e3,p=Math.PI/180,dLat=(b.lat-a.lat)*p,dLng=(b.lng-a.lng)*p,x=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(a.lat*p)*Math.cos(b.lat*p)*Math.sin(dLng/2)*Math.sin(dLng/2);return R*2*Math.atan2(Math.sqrt(x),Math.sqrt(1-x));}\n"
            + "\n"
            + "branches.forEach(function(b){b.dist=haversine({lat:userLat,lng:userLng},b);b.distKm=(b.dist/1000).toFixed(1);b.walkMin=Math.round(b.dist/80);b.driveMin=Math.max(1,Math.round(b.dist/500));});\n"
            + "branches.sort(function(a,b){return a.dist-b.dist;});\n"
            + "\n"
            + "var bankIcon=L.divIcon({html:'<div style=\"background:linear-gradient(135deg,#2259d6,#2c83fe);width:32px;height:32px;border-radius:8px;border:2px solid white;box-shadow:0 2px 10px rgba(0,0,0,0.2);display:flex;align-items:center;justify-content:center;color:white;font-weight:bold;font-size:14px;\">&#127974;</div>',iconSize:[36,36],iconAnchor:[18,18],className:''});\n"
            + "\n"
            + "var routeLines=[];\n"
            + "var markers=[];\n"
            + "\n"
            + "branches.forEach(function(b,i){\n"
            + "  var isClosest=(i===0);\n"
            + "  var m=L.marker([b.lat,b.lng],{icon:bankIcon}).addTo(map);\n"
            + "  m.bindPopup('<div class=\"popup-title\">'+b.name+'</div>'"
            + "    +'<div class=\"popup-info\">&#128205; '+b.addr+'<br/>&#128222; '+b.phone+'<br/>&#128338; '+b.hours+'</div>'"
            + "    +'<div class=\"popup-time\">&#128694; '+b.walkMin+' min a pied &nbsp;|&nbsp; &#128663; '+b.driveMin+' min en voiture</div>'"
            + "    +(isClosest?'<div style=\"margin-top:8px\"><span class=\"closest-badge\">&#11088; Agence la plus proche</span></div>':''),{maxWidth:280});\n"
            + "  markers.push(m);\n"
            + "  if(isClosest) m.openPopup();\n"
            + "});\n"
            + "\n"
            + "var listHtml='';\n"
            + "branches.forEach(function(b,i){\n"
            + "  var isClosest=(i===0);\n"
            + "  listHtml+='<div class=\"branch-item\">'"
            + "    +'<div class=\"branch-name\">'+b.name+(isClosest?' <span class=\"closest-badge\">&#11088; Plus proche</span>':'')+'</div>'"
            + "    +'<div class=\"branch-addr\">'+b.addr+'</div>'"
            + "    +'<div class=\"branch-dist\">&#128205; '+b.distKm+' km &bull; &#128694; '+b.walkMin+' min &bull; &#128663; '+b.driveMin+' min</div>'"
            + "    +'<button class=\"route-btn\" id=\"routeBtn'+i+'\" onclick=\"toggleRoute('+i+')\">&#128506;&#65039; Afficher itineraire</button>'"
            + "    +'</div>';\n"
            + "});\n"
            + "document.getElementById('branch-list').innerHTML=listHtml;\n"
            + "\n"
            + "function toggleRoute(idx){\n"
            + "  var btn=document.getElementById('routeBtn'+idx);\n"
            + "  if(routeLines[idx]){\n"
            + "    map.removeLayer(routeLines[idx]);\n"
            + "    routeLines[idx]=null;\n"
            + "    btn.innerHTML='&#128506;&#65039; Afficher itineraire';\n"
            + "    btn.className='route-btn';\n"
            + "    return;\n"
            + "  }\n"
            + "  var b=branches[idx];\n"
            + "  var midLat=(userLat+b.lat)/2+(Math.random()-0.5)*0.003;\n"
            + "  var midLng=(userLng+b.lng)/2+(Math.random()-0.5)*0.003;\n"
            + "  routeLines[idx]=L.polyline([[userLat,userLng],[midLat,midLng],[b.lat,b.lng]],{color:'#2259d6',weight:4,opacity:0.8,dashArray:'8,8'}).addTo(map);\n"
            + "  map.fitBounds(routeLines[idx].getBounds().pad(0.2));\n"
            + "  btn.innerHTML='&#10060; Masquer itineraire';\n"
            + "  btn.className='route-btn active';\n"
            + "  markers[idx].openPopup();\n"
            + "}\n"
            + "\n"
            + "</script></body></html>";

        try {
            File tmpFile = File.createTempFile("unibank_map_", ".html");
            tmpFile.deleteOnExit();
            java.nio.file.Files.writeString(tmpFile.toPath(), html, java.nio.charset.StandardCharsets.UTF_8);
            engine.load(tmpFile.toURI().toString());
        } catch (IOException e) {
            engine.loadContent("<h2>Erreur de chargement de la carte</h2><p>" + e.getMessage() + "</p>");
        }
    }

    @FXML
    public void showProfile(ActionEvent event) {
        showView(profileView);
        setActiveButton(null);
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        SessionManager.getInstance().endSession();
        navigateToLogin(event);
    }

    @FXML
    public void handleChangePassword(ActionEvent event) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.setTitle("Changer le mot de passe");
        
        VBox dialogContent = new VBox(20);
        dialogContent.setAlignment(Pos.TOP_CENTER);
        dialogContent.setPadding(new Insets(30));
        dialogContent.setStyle("-fx-background-color: white; -fx-background-radius: 16;");
        dialogContent.setPrefWidth(420);
        
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label keyIcon = new Label("🔑");
        keyIcon.setStyle("-fx-font-size: 24px;");
        Label titleLabel = new Label("Changer le mot de passe");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(keyIcon, titleLabel);
        
        Label subtitleLabel = new Label("Entrez votre mot de passe actuel et choisissez un nouveau mot de passe sécurisé.");
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b; -fx-wrap-text: true;");
        subtitleLabel.setWrapText(true);
        
        VBox formBox = new VBox(16);
        
        VBox currentPasswordBox = new VBox(6);
        Label currentPasswordLabel = new Label("Mot de passe actuel");
        currentPasswordLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        PasswordField currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Entrez votre mot de passe actuel");
        currentPasswordField.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-padding: 12;");
        Label currentPasswordError = new Label();
        currentPasswordError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        currentPasswordError.setVisible(false);
        currentPasswordError.setManaged(false);
        currentPasswordBox.getChildren().addAll(currentPasswordLabel, currentPasswordField, currentPasswordError);
        
        VBox newPasswordBox = new VBox(6);
        Label newPasswordLabel = new Label("Nouveau mot de passe");
        newPasswordLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("Au moins 8 caractères");
        newPasswordField.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-padding: 12;");
        Label newPasswordError = new Label();
        newPasswordError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        newPasswordError.setVisible(false);
        newPasswordError.setManaged(false);
        newPasswordBox.getChildren().addAll(newPasswordLabel, newPasswordField, newPasswordError);
        
        VBox confirmPasswordBox = new VBox(6);
        Label confirmPasswordLabel = new Label("Confirmer le nouveau mot de passe");
        confirmPasswordLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Répétez le nouveau mot de passe");
        confirmPasswordField.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-padding: 12;");
        Label confirmPasswordError = new Label();
        confirmPasswordError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        confirmPasswordError.setVisible(false);
        confirmPasswordError.setManaged(false);
        confirmPasswordBox.getChildren().addAll(confirmPasswordLabel, confirmPasswordField, confirmPasswordError);
        
        Label messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
        
        formBox.getChildren().addAll(currentPasswordBox, newPasswordBox, confirmPasswordBox, messageLabel);
        
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        
        Button cancelButton = new Button("Annuler");
        cancelButton.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelButton.setOnAction(e -> dialog.close());
        
        Button saveButton = new Button("Enregistrer");
        saveButton.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        
        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setPrefSize(24, 24);
        loadingIndicator.setVisible(false);
        
        saveButton.setOnAction(e -> {
            currentPasswordError.setVisible(false);
            currentPasswordError.setManaged(false);
            newPasswordError.setVisible(false);
            newPasswordError.setManaged(false);
            confirmPasswordError.setVisible(false);
            confirmPasswordError.setManaged(false);
            messageLabel.setVisible(false);
            messageLabel.setManaged(false);
            
            String currentPassword = currentPasswordField.getText();
            String newPassword = newPasswordField.getText();
            String confirmPassword = confirmPasswordField.getText();
            
            boolean isValid = true;
            
            if (currentPassword.isEmpty()) {
                currentPasswordError.setText("Le mot de passe actuel est requis");
                currentPasswordError.setVisible(true);
                currentPasswordError.setManaged(true);
                isValid = false;
            }
            
            ValidationUtils.ValidationResult passwordValidation = ValidationUtils.validatePassword(newPassword);
            if (!passwordValidation.isValid()) {
                newPasswordError.setText(passwordValidation.getErrorMessage());
                newPasswordError.setVisible(true);
                newPasswordError.setManaged(true);
                isValid = false;
            }
            
            if (!newPassword.equals(confirmPassword)) {
                confirmPasswordError.setText("Les mots de passe ne correspondent pas");
                confirmPasswordError.setVisible(true);
                confirmPasswordError.setManaged(true);
                isValid = false;
            }
            
            if (!isValid) return;
            
            saveButton.setDisable(true);
            cancelButton.setDisable(true);
            loadingIndicator.setVisible(true);
            
            new Thread(() -> {
                try {
                    boolean currentPasswordValid = utilisateurService.verifyCurrentPassword(
                        currentUser.getIdUtilisateur(), currentPassword);
                    
                    Platform.runLater(() -> {
                        if (!currentPasswordValid) {
                            currentPasswordError.setText("Mot de passe actuel incorrect");
                            currentPasswordError.setVisible(true);
                            currentPasswordError.setManaged(true);
                            saveButton.setDisable(false);
                            cancelButton.setDisable(false);
                            loadingIndicator.setVisible(false);
                            return;
                        }
                        
                        try {
                            boolean updated = utilisateurService.updatePassword(
                                currentUser.getIdUtilisateur(), newPassword);
                            
                            loadingIndicator.setVisible(false);
                            
                            if (updated) {
                                emailService.sendPasswordChangedEmail(currentUser.getEmail(), currentUser.getFullName());
                                
                                messageLabel.setText("Mot de passe modifié avec succès !");
                                messageLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #d1fae5; -fx-background-radius: 8;");
                                messageLabel.setVisible(true);
                                messageLabel.setManaged(true);
                                
                                new Thread(() -> {
                                    try {
                                        Thread.sleep(1500);
                                        Platform.runLater(dialog::close);
                                    } catch (InterruptedException ex) {
                                        ex.printStackTrace();
                                    }
                                }).start();
                            } else {
                                messageLabel.setText("Erreur lors de la modification. Veuillez réessayer.");
                                messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                                messageLabel.setVisible(true);
                                messageLabel.setManaged(true);
                                saveButton.setDisable(false);
                                cancelButton.setDisable(false);
                            }
                        } catch (SQLException ex) {
                            loadingIndicator.setVisible(false);
                            messageLabel.setText("Erreur de base de données.");
                            messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                            messageLabel.setVisible(true);
                            messageLabel.setManaged(true);
                            saveButton.setDisable(false);
                            cancelButton.setDisable(false);
                            ex.printStackTrace();
                        }
                    });
                } catch (SQLException ex) {
                    Platform.runLater(() -> {
                        loadingIndicator.setVisible(false);
                        messageLabel.setText("Erreur de connexion à la base de données.");
                        messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                        messageLabel.setVisible(true);
                        messageLabel.setManaged(true);
                        saveButton.setDisable(false);
                        cancelButton.setDisable(false);
                    });
                    ex.printStackTrace();
                }
            }).start();
        });
        
        buttonBox.getChildren().addAll(loadingIndicator, cancelButton, saveButton);
        
        dialogContent.getChildren().addAll(header, subtitleLabel, formBox, buttonBox);
        
        VBox wrapper = new VBox(dialogContent);
        wrapper.setAlignment(Pos.CENTER);
        wrapper.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        wrapper.setPadding(new Insets(50));
        wrapper.setOnMouseClicked(ev -> {
            if (ev.getTarget() == wrapper) {
                dialog.close();
            }
        });
        
        Scene dialogScene = new Scene(wrapper, 520, 520);
        dialogScene.setFill(null);
        dialog.setScene(dialogScene);
        dialog.showAndWait();
    }

    @FXML
    public void handleChangeEmail(ActionEvent event) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.setTitle("Modifier l'email");
        
        VBox dialogContent = new VBox(20);
        dialogContent.setAlignment(Pos.TOP_CENTER);
        dialogContent.setPadding(new Insets(30));
        dialogContent.setStyle("-fx-background-color: white; -fx-background-radius: 16;");
        dialogContent.setPrefWidth(420);
        
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label emailIcon = new Label("✉️");
        emailIcon.setStyle("-fx-font-size: 24px;");
        Label titleLabel = new Label("Modifier l'adresse email");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(emailIcon, titleLabel);
        
        Label subtitleLabel = new Label("Entrez votre nouvelle adresse email. Un email de confirmation sera envoyé.");
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b; -fx-wrap-text: true;");
        subtitleLabel.setWrapText(true);
        
        VBox formBox = new VBox(16);
        
        VBox currentEmailBox = new VBox(6);
        Label currentEmailLabel = new Label("Email actuel");
        currentEmailLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        Label currentEmailValue = new Label(currentUser.getEmail());
        currentEmailValue.setStyle("-fx-font-size: 14px; -fx-text-fill: #1e293b; -fx-background-color: #f1f5f9; -fx-padding: 12; -fx-background-radius: 8;");
        currentEmailBox.getChildren().addAll(currentEmailLabel, currentEmailValue);
        
        VBox newEmailBox = new VBox(6);
        Label newEmailLabel = new Label("Nouvel email");
        newEmailLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        TextField newEmailField = new TextField();
        newEmailField.setPromptText("exemple@email.com");
        newEmailField.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-padding: 12;");
        Label newEmailError = new Label();
        newEmailError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        newEmailError.setVisible(false);
        newEmailError.setManaged(false);
        newEmailBox.getChildren().addAll(newEmailLabel, newEmailField, newEmailError);
        
        VBox confirmEmailBox = new VBox(6);
        Label confirmEmailLabel = new Label("Confirmer le nouvel email");
        confirmEmailLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        TextField confirmEmailField = new TextField();
        confirmEmailField.setPromptText("Répétez le nouvel email");
        confirmEmailField.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 8; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-padding: 12;");
        Label confirmEmailError = new Label();
        confirmEmailError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        confirmEmailError.setVisible(false);
        confirmEmailError.setManaged(false);
        confirmEmailBox.getChildren().addAll(confirmEmailLabel, confirmEmailField, confirmEmailError);
        
        Label messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
        
        formBox.getChildren().addAll(currentEmailBox, newEmailBox, confirmEmailBox, messageLabel);
        
        HBox buttonBox = new HBox(12);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        
        Button cancelButton = new Button("Annuler");
        cancelButton.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #475569; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelButton.setOnAction(e -> dialog.close());
        
        Button saveButton = new Button("Enregistrer");
        saveButton.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 24; -fx-background-radius: 8; -fx-cursor: hand;");
        
        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setPrefSize(24, 24);
        loadingIndicator.setVisible(false);
        
        saveButton.setOnAction(e -> {
            newEmailError.setVisible(false);
            newEmailError.setManaged(false);
            confirmEmailError.setVisible(false);
            confirmEmailError.setManaged(false);
            messageLabel.setVisible(false);
            messageLabel.setManaged(false);
            
            String newEmail = newEmailField.getText().trim();
            String confirmEmail = confirmEmailField.getText().trim();
            
            boolean isValid = true;
            
            ValidationUtils.ValidationResult emailValidation = ValidationUtils.validateEmail(newEmail);
            if (!emailValidation.isValid()) {
                newEmailError.setText(emailValidation.getErrorMessage());
                newEmailError.setVisible(true);
                newEmailError.setManaged(true);
                isValid = false;
            }
            
            if (!newEmail.equals(confirmEmail)) {
                confirmEmailError.setText("Les emails ne correspondent pas");
                confirmEmailError.setVisible(true);
                confirmEmailError.setManaged(true);
                isValid = false;
            }
            
            if (newEmail.equalsIgnoreCase(currentUser.getEmail())) {
                newEmailError.setText("Le nouvel email doit être différent de l'ancien");
                newEmailError.setVisible(true);
                newEmailError.setManaged(true);
                isValid = false;
            }
            
            if (!isValid) return;
            
            saveButton.setDisable(true);
            cancelButton.setDisable(true);
            loadingIndicator.setVisible(true);
            
            new Thread(() -> {
                try {
                    boolean emailExists = utilisateurService.emailExists(newEmail);
                    
                    Platform.runLater(() -> {
                        if (emailExists) {
                            newEmailError.setText("Cet email est déjà utilisé");
                            newEmailError.setVisible(true);
                            newEmailError.setManaged(true);
                            saveButton.setDisable(false);
                            cancelButton.setDisable(false);
                            loadingIndicator.setVisible(false);
                            return;
                        }
                        
                        try {
                            boolean updated = utilisateurService.updateEmail(
                                currentUser.getIdUtilisateur(), newEmail);
                            
                            loadingIndicator.setVisible(false);
                            
                            if (updated) {
                                currentUser.setEmail(newEmail);
                                
                                profileEmailLabel.setText(newEmail);
                                profileEmailHeaderLabel.setText(newEmail);
                                
                                messageLabel.setText("Email modifié avec succès !");
                                messageLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #d1fae5; -fx-background-radius: 8;");
                                messageLabel.setVisible(true);
                                messageLabel.setManaged(true);
                                
                                new Thread(() -> {
                                    try {
                                        Thread.sleep(1500);
                                        Platform.runLater(dialog::close);
                                    } catch (InterruptedException ex) {
                                        ex.printStackTrace();
                                    }
                                }).start();
                            } else {
                                messageLabel.setText("Erreur lors de la modification. Veuillez réessayer.");
                                messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                                messageLabel.setVisible(true);
                                messageLabel.setManaged(true);
                                saveButton.setDisable(false);
                                cancelButton.setDisable(false);
                            }
                        } catch (SQLException ex) {
                            loadingIndicator.setVisible(false);
                            messageLabel.setText("Erreur de base de données.");
                            messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                            messageLabel.setVisible(true);
                            messageLabel.setManaged(true);
                            saveButton.setDisable(false);
                            cancelButton.setDisable(false);
                            ex.printStackTrace();
                        }
                    });
                } catch (SQLException ex) {
                    Platform.runLater(() -> {
                        loadingIndicator.setVisible(false);
                        messageLabel.setText("Erreur de connexion à la base de données.");
                        messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 8;");
                        messageLabel.setVisible(true);
                        messageLabel.setManaged(true);
                        saveButton.setDisable(false);
                        cancelButton.setDisable(false);
                    });
                    ex.printStackTrace();
                }
            }).start();
        });
        
        buttonBox.getChildren().addAll(loadingIndicator, cancelButton, saveButton);
        
        dialogContent.getChildren().addAll(header, subtitleLabel, formBox, buttonBox);
        
        VBox wrapper = new VBox(dialogContent);
        wrapper.setAlignment(Pos.CENTER);
        wrapper.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        wrapper.setPadding(new Insets(50));
        wrapper.setOnMouseClicked(ev -> {
            if (ev.getTarget() == wrapper) {
                dialog.close();
            }
        });
        
        Scene dialogScene = new Scene(wrapper, 520, 480);
        dialogScene.setFill(null);
        dialog.setScene(dialogScene);
        dialog.showAndWait();
    }

    // chatbot setup
    private void setupChatbot() {
        Platform.runLater(() -> {
            Scene scene = contentStack.getScene();
            if (scene == null) return;

            Parent root = scene.getRoot();
            // Wrap root in a StackPane to overlay chatbot
            StackPane overlayRoot = new StackPane();
            overlayRoot.getChildren().add(root);

            // floating chat button
            chatFab = new Button("💬");
            chatFab.setStyle(
                "-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 22px; " +
                "-fx-min-width: 56; -fx-min-height: 56; -fx-max-width: 56; -fx-max-height: 56; " +
                "-fx-background-radius: 28; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(34,89,214,0.4), 12, 0, 0, 4);"
            );
            chatFab.setOnAction(e -> toggleChat());
            StackPane.setAlignment(chatFab, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(chatFab, new Insets(0, 30, 30, 0));

            // chat panel
            chatPanel = buildChatPanel();
            chatPanel.setVisible(false);
            chatPanel.setManaged(false);
            StackPane.setAlignment(chatPanel, Pos.BOTTOM_RIGHT);
            StackPane.setMargin(chatPanel, new Insets(0, 30, 100, 0));

            overlayRoot.getChildren().addAll(chatPanel, chatFab);

            scene.setRoot(overlayRoot);
        });
    }

    private VBox buildChatPanel() {
        VBox panel = new VBox(0);
        panel.setMaxWidth(380);
        panel.setMaxHeight(500);
        panel.setPrefWidth(380);
        panel.setPrefHeight(500);
        panel.setStyle(
            "-fx-background-color: white; -fx-background-radius: 16; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);"
        );

        // header
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle(
            "-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); " +
            "-fx-padding: 16 20; -fx-background-radius: 16 16 0 0;"
        );

        Label botAvatar = new Label("🤖");
        botAvatar.setStyle("-fx-font-size: 24px;");

        VBox headerInfo = new VBox(2);
        Label headerTitle = new Label("Assistant UniBank+");
        headerTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label headerSub = new Label("IA locale · Toujours disponible");
        headerSub.setStyle("-fx-font-size: 11px; -fx-text-fill: rgba(255,255,255,0.8);");
        headerInfo.getChildren().addAll(headerTitle, headerSub);
        HBox.setHgrow(headerInfo, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.setStyle(
            "-fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white; " +
            "-fx-font-size: 14px; -fx-min-width: 30; -fx-min-height: 30; " +
            "-fx-background-radius: 15; -fx-cursor: hand;"
        );
        closeBtn.setOnAction(e -> toggleChat());

        header.getChildren().addAll(botAvatar, headerInfo, closeBtn);

        // messages area
        chatMessages = new VBox(10);
        chatMessages.setStyle("-fx-padding: 16;");
        chatMessages.setAlignment(Pos.TOP_LEFT);

        ScrollPane scroll = new ScrollPane(chatMessages);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: #f8fafc; -fx-background: #f8fafc; -fx-border-color: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        chatMessages.heightProperty().addListener((obs, o, n) -> scroll.setVvalue(1.0));

        // Welcome message
        addBotMessage("Bonjour ! 👋 Je suis l'assistant UniBank+. Posez-moi une question sur l'application ou utilisez le micro pour parler.");

        // input bar
        HBox inputBar = new HBox(8);
        inputBar.setAlignment(Pos.CENTER);
        inputBar.setStyle("-fx-padding: 12 16; -fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-width: 1 0 0 0;");

        Button micBtn = new Button("🎤");
        micBtn.setStyle(
            "-fx-background-color: #f1f5f9; -fx-font-size: 16px; " +
            "-fx-min-width: 40; -fx-min-height: 40; -fx-max-width: 40; -fx-max-height: 40; " +
            "-fx-background-radius: 20; -fx-cursor: hand;"
        );
        micBtn.setOnAction(e -> handleMicButton(micBtn));

        chatInput = new TextField();
        chatInput.setPromptText("Tapez votre message...");
        chatInput.setStyle(
            "-fx-background-color: #f1f5f9; -fx-background-radius: 20; " +
            "-fx-padding: 10 16; -fx-font-size: 13px; -fx-border-color: transparent;"
        );
        HBox.setHgrow(chatInput, Priority.ALWAYS);
        chatInput.setOnAction(e -> sendMessage());

        Button sendBtn = new Button("➤");
        sendBtn.setStyle(
            "-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 16px; " +
            "-fx-min-width: 40; -fx-min-height: 40; -fx-max-width: 40; -fx-max-height: 40; " +
            "-fx-background-radius: 20; -fx-cursor: hand;"
        );
        sendBtn.setOnAction(e -> sendMessage());

        inputBar.getChildren().addAll(micBtn, chatInput, sendBtn);

        panel.getChildren().addAll(header, scroll, inputBar);
        return panel;
    }

    private void toggleChat() {
        chatOpen = !chatOpen;
        chatPanel.setVisible(chatOpen);
        chatPanel.setManaged(chatOpen);
        chatFab.setText(chatOpen ? "✕" : "💬");
        if (chatOpen) {
            Platform.runLater(() -> chatInput.requestFocus());
        }
    }

    private void sendMessage() {
        String text = chatInput.getText().trim();
        if (text.isEmpty()) return;

        addUserMessage(text);
        chatInput.clear();

        // Show typing indicator
        HBox typing = createTypingIndicator();
        chatMessages.getChildren().add(typing);

        new Thread(() -> {
            String response = ChatbotService.chat(text);
            Platform.runLater(() -> {
                chatMessages.getChildren().remove(typing);
                addBotMessage(response);
            });
        }).start();
    }

    private void addUserMessage(String text) {
        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(260);
        msg.setStyle(
            "-fx-background-color: #2259d6; -fx-text-fill: white; " +
            "-fx-padding: 10 14; -fx-background-radius: 16 16 4 16; -fx-font-size: 13px;"
        );

        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_RIGHT);
        row.getChildren().add(msg);
        chatMessages.getChildren().add(row);
    }

    private void addBotMessage(String text) {
        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(260);
        msg.setStyle(
            "-fx-background-color: #e2e8f0; -fx-text-fill: #1e293b; " +
            "-fx-padding: 10 14; -fx-background-radius: 16 16 16 4; -fx-font-size: 13px;"
        );

        // TTS button
        Button speakBtn = new Button("🔊");
        speakBtn.setStyle(
            "-fx-background-color: transparent; -fx-font-size: 12px; " +
            "-fx-min-width: 28; -fx-min-height: 28; -fx-max-width: 28; -fx-max-height: 28; " +
            "-fx-padding: 0; -fx-cursor: hand; -fx-opacity: 0.5;"
        );
        speakBtn.setOnMouseEntered(e -> speakBtn.setStyle(speakBtn.getStyle().replace("-fx-opacity: 0.5;", "-fx-opacity: 1.0;")));
        speakBtn.setOnMouseExited(e -> speakBtn.setStyle(speakBtn.getStyle().replace("-fx-opacity: 1.0;", "-fx-opacity: 0.5;")));
        speakBtn.setOnAction(e -> {
            if (currentTtsProcess != null && currentTtsProcess.isAlive()) {
                currentTtsProcess.destroyForcibly();
                currentTtsProcess = null;
                if (currentTtsButton != null) {
                    currentTtsButton.setText("🔊");
                }
                if (currentTtsButton == speakBtn) {
                    currentTtsButton = null;
                    return;
                }
            }
            speakBtn.setText("⏳");
            currentTtsButton = speakBtn;
            new Thread(() -> {
                try {
                    String cleanText = text.replace("\"", "\\\"").replace("'", "'");
                    ProcessBuilder pb = new ProcessBuilder("say", "-v", "Thomas", cleanText);
                    Process process = pb.start();
                    currentTtsProcess = process;
                    process.waitFor();
                    Platform.runLater(() -> {
                        speakBtn.setText("🔊");
                        if (currentTtsButton == speakBtn) {
                            currentTtsProcess = null;
                            currentTtsButton = null;
                        }
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        speakBtn.setText("🔊");
                        currentTtsProcess = null;
                        currentTtsButton = null;
                    });
                }
            }).start();
        });

        VBox msgBox = new VBox(2);
        msgBox.getChildren().addAll(msg, speakBtn);

        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label avatar = new Label("🤖");
        avatar.setStyle("-fx-font-size: 18px;");
        row.getChildren().addAll(avatar, msgBox);
        chatMessages.getChildren().add(row);
    }

    private HBox createTypingIndicator() {
        Label dots = new Label("●  ●  ●");
        dots.setStyle(
            "-fx-background-color: #e2e8f0; -fx-text-fill: #94a3b8; " +
            "-fx-padding: 10 14; -fx-background-radius: 16; -fx-font-size: 13px;"
        );
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label avatar = new Label("🤖");
        avatar.setStyle("-fx-font-size: 18px;");
        row.getChildren().addAll(avatar, dots);
        return row;
    }

    // mic button handler
    private void handleMicButton(Button micBtn) {
        if (isRecording) {
            stopRecording(micBtn);
        } else {
            startRecording(micBtn);
        }
    }

    private void startRecording(Button micBtn) {
        try {
            AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                addBotMessage("Microphone non disponible sur cet appareil.");
                return;
            }

            audioLine = (TargetDataLine) AudioSystem.getLine(info);
            audioLine.open(format);
            audioLine.start();
            audioBuffer = new ByteArrayOutputStream();
            isRecording = true;

            micBtn.setText("⏹");
            micBtn.setStyle(
                "-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 16px; " +
                "-fx-min-width: 40; -fx-min-height: 40; -fx-max-width: 40; -fx-max-height: 40; " +
                "-fx-background-radius: 20; -fx-cursor: hand;"
            );

            new Thread(() -> {
                byte[] buf = new byte[4096];
                while (isRecording) {
                    int read = audioLine.read(buf, 0, buf.length);
                    if (read > 0) {
                        audioBuffer.write(buf, 0, read);
                    }
                }
            }).start();

        } catch (Exception e) {
            addBotMessage("Erreur microphone: " + e.getMessage());
        }
    }

    private void stopRecording(Button micBtn) {
        isRecording = false;
        if (audioLine != null) {
            audioLine.stop();
            audioLine.close();
        }

        micBtn.setText("🎤");
        micBtn.setStyle(
            "-fx-background-color: #f1f5f9; -fx-font-size: 16px; " +
            "-fx-min-width: 40; -fx-min-height: 40; -fx-max-width: 40; -fx-max-height: 40; " +
            "-fx-background-radius: 20; -fx-cursor: hand;"
        );

        byte[] audioData = audioBuffer.toByteArray();
        if (audioData.length < 1000) {
            addBotMessage("Enregistrement trop court. Maintenez le bouton plus longtemps.");
            return;
        }

        addUserMessage("🎤 Message vocal...");

        // Show typing indicator
        HBox typing = createTypingIndicator();
        chatMessages.getChildren().add(typing);

        new Thread(() -> {
            try {
                // Save as WAV file
                AudioFormat format = new AudioFormat(16000, 16, 1, true, false);
                File wavFile = File.createTempFile("unibank_voice_", ".wav");
                wavFile.deleteOnExit();

                ByteArrayInputStream bais = new ByteArrayInputStream(audioData);
                AudioInputStream ais = new AudioInputStream(bais, format, audioData.length / format.getFrameSize());
                AudioSystem.write(ais, AudioFileFormat.Type.WAVE, wavFile);

                // Transcribe
                String transcription = ChatbotService.transcribe(wavFile);

                if (transcription != null && !transcription.isBlank()) {
                    // Get chatbot answer for transcription
                    String answer = ChatbotService.chat(transcription);
                    Platform.runLater(() -> {
                        chatMessages.getChildren().remove(typing);
                        // Replace "Message vocal..." with actual transcription
                        addBotMessage("📝 \"" + transcription.trim() + "\"");
                        addBotMessage(answer);
                    });
                } else {
                    Platform.runLater(() -> {
                        chatMessages.getChildren().remove(typing);
                        addBotMessage("Je n'ai pas pu comprendre l'audio. Réessayez ou tapez votre question.");
                    });
                }

                wavFile.delete();
            } catch (Exception e) {
                Platform.runLater(() -> {
                    chatMessages.getChildren().remove(typing);
                    addBotMessage("Erreur de transcription: " + e.getMessage());
                });
            }
        }).start();
    }

    private void navigateToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/auth/login.fxml"));
            Parent root = loader.load();
            Stage stage;
            if (event != null) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else if (contentStack != null && contentStack.getScene() != null) {
                stage = (Stage) contentStack.getScene().getWindow();
            } else {
                return;
            }
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("UniBank+ - Connexion");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /*******************************************************************************************************************/
    @FXML private VBox reclamationView;
    @FXML private Button btnReclamation;
    private AjouterReclamation reclamationViewController;


    @FXML
    public void showReclamation(ActionEvent event) {
        try {
            setActiveButton(btnReclamation);

            // Cacher toutes les vues
            showView(reclamationView);

            // Charger le FXML si nécessaire
            if (reclamationView.getChildren().isEmpty()) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/AjouterReclamation.fxml"));
                Parent reclamationContent = loader.load();
                reclamationViewController = loader.getController();

                // Passer l'ID du client
                if (reclamationViewController != null && currentUser != null) {
                    reclamationViewController.setClientId(currentUser.getIdUtilisateur());
                }

                reclamationView.getChildren().add(reclamationContent);
            } else {
                // Si déjà chargé, mettre à jour l'ID client
                if (reclamationViewController != null && currentUser != null) {
                    reclamationViewController.setClientId(currentUser.getIdUtilisateur());
                }
            }

            // Rafraîchir les données
            if (reclamationViewController != null) {
                reclamationViewController.afficherMesReclamations();
                reclamationViewController.actualiserBadgeNotification();
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur",
                    "Impossible de charger la vue des réclamations: " + e.getMessage());
        }
    }

    // Ajoutez cette méthode d'alerte
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }


}

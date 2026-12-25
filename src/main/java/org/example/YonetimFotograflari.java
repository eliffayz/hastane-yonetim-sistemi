package org.example;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Uygulamayla gelen resimler kaynak dosyada; kullanıcının seçtiği resimler ayrı veri klasöründe. */
final class YonetimFotograflari {
    private static final long MAX_BOYUT = 12L * 1024 * 1024;
    private final Path klasor;
    private final String tur;
    private final Map<String, Image> onbellek = new HashMap<>();

    YonetimFotograflari(Path veriDosyasi, String tur) {
        if (!tur.equals("stok") && !tur.equals("cihaz")) throw new IllegalArgumentException("Geçersiz fotoğraf türü.");
        this.tur = tur;
        this.klasor = veriDosyasi.toAbsolutePath().resolveSibling("yonetim-fotograflari").resolve(tur);
    }

    private Path ozelYol(String kod) {
        try {
            String ad = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(kod.getBytes(StandardCharsets.UTF_8)));
            return klasor.resolve(ad + ".img");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 kullanılamıyor.", e);
        }
    }

    Image fotograf(String kod) {
        if (onbellek.containsKey(kod)) return onbellek.get(kod);
        Image img = null;
        Path yol = ozelYol(kod);
        if (Files.isRegularFile(yol)) {
            try (InputStream in = Files.newInputStream(yol)) {
                img = new Image(in, 480, 480, true, true);
                if (img.isError()) img = null;
            } catch (IOException | RuntimeException e) { img = null; }
        }
        if (img == null && kod.matches(tur.equals("stok") ? "ORN-[0-9]{3}" : "ORN-C[0-9]{2}")) {
            try (InputStream in = getClass().getResourceAsStream("/images/yonetim/" + tur + "/" + kod + ".jpg")) {
                if (in != null) {
                    img = new Image(in,480,480,true,true);
                    if (img.isError()) img=null;
                }
            } catch (IOException | RuntimeException e) { img = null; }
        }
        onbellek.put(kod,img);
        return img;
    }

    private void kaydet(String kod,Path dosya) throws IOException {
        long boyut = Files.size(dosya);
        if (boyut == 0 || boyut > MAX_BOYUT)
            throw new IOException("Fotoğraf 12 MB'dan küçük ve boş olmayan bir görüntü olmalıdır.");
        try (InputStream in=Files.newInputStream(dosya)) {
            Image test=new Image(in,480,480,true,true);
            if(test.isError() || test.getWidth()<=0 || test.getHeight()<=0)
                throw new IOException("Görüntü okunamadı. PNG veya JPEG dosyası seçin.");
        }
        Files.createDirectories(klasor);
        Path tmp=Files.createTempFile(klasor,"foto-",".tmp");
        try {
            Files.copy(dosya,tmp,StandardCopyOption.REPLACE_EXISTING);
            try {Files.move(tmp,ozelYol(kod),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,ozelYol(kod),StandardCopyOption.REPLACE_EXISTING);}
            onbellek.remove(kod);
        } finally {Files.deleteIfExists(tmp);}
    }

    <T> TableColumn<T,String> fotografSutunu(Function<T,String> kod) {
        TableColumn<T,String> c=new TableColumn<>("Fotoğraf");
        c.setCellValueFactory(f->new ReadOnlyObjectWrapper<>(kod.apply(f.getValue())));
        c.setMinWidth(62);c.setPrefWidth(70);c.setSortable(false);
        c.setCellFactory(t->new TableCell<>() {
            private final ImageView gorsel=new ImageView();
            {gorsel.setFitWidth(55);gorsel.setFitHeight(42);gorsel.setPreserveRatio(true);gorsel.setSmooth(true);setAlignment(Pos.CENTER);}
            @Override protected void updateItem(String id,boolean bos){
                super.updateItem(id,bos);
                Image img=bos||id==null?null:fotograf(id);
                gorsel.setImage(img);setGraphic(img==null?null:gorsel);
                setText(!bos&&id!=null&&img==null?"—":null);
            }
        });
        return c;
    }

    void detayAc(Window sahip,String kod,String baslik,String bilgi,Runnable yenile){
        Dialog<Void> d=new Dialog<>();if(sahip!=null)d.initOwner(sahip);
        d.setTitle("DC MEDICA | Kayıt detayı");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.getDialogPane().setPrefWidth(710);
        ImageView buyuk=new ImageView();
        buyuk.setFitWidth(235);buyuk.setFitHeight(215);buyuk.setPreserveRatio(true);buyuk.setSmooth(true);
        Label yok=new Label("Fotoğraf yok");yok.setStyle("-fx-text-fill:#60788B;");
        StackPane foto=new StackPane(yok,buyuk);foto.setMinSize(250,230);foto.setPrefSize(250,230);
        foto.setStyle("-fx-background-color:white;-fx-border-color:#DCE7EE;-fx-border-radius:12;-fx-background-radius:12;");
        Runnable fotoYenile=()->{Image img=fotograf(kod);buyuk.setImage(img);yok.setVisible(img==null);};
        fotoYenile.run();
        Button yukle=new Button("Fotoğraf ekle / değiştir"), kaldir=new Button("Özel fotoğrafı kaldır");
        yukle.setStyle("-fx-background-color:#103653;-fx-text-fill:white;-fx-background-radius:8;-fx-padding:9 12;");
        kaldir.setDisable(!Files.isRegularFile(ozelYol(kod)));
        yukle.setOnAction(e->{
            FileChooser c=new FileChooser();c.setTitle("Cihaz veya malzeme fotoğrafı seç");
            c.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG / JPEG","*.png","*.jpg","*.jpeg","*.PNG","*.JPG","*.JPEG"));
            var dosya=c.showOpenDialog(d.getDialogPane().getScene().getWindow());
            if(dosya==null)return;
            try{kaydet(kod,dosya.toPath());fotoYenile.run();kaldir.setDisable(false);yenile.run();}
            catch(IOException | RuntimeException ex){hata(d,ex);}
        });
        kaldir.setOnAction(e->{
            Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Seçtiğin özel fotoğraf kaldırılacak. Örnek kayıtta varsayılan fotoğraf geri gelir.",ButtonType.OK,ButtonType.CANCEL);
            a.initOwner(d.getDialogPane().getScene().getWindow());
            if(a.showAndWait().filter(ButtonType.OK::equals).isEmpty())return;
            try{Files.deleteIfExists(ozelYol(kod));onbellek.remove(kod);fotoYenile.run();kaldir.setDisable(true);yenile.run();}
            catch(IOException ex){hata(d,ex);}
        });
        Label ad=new Label(baslik);ad.setWrapText(true);
        ad.setStyle("-fx-font-size:21px;-fx-font-weight:bold;-fx-text-fill:#103653;");
        Label bilgiler=new Label(bilgi);bilgiler.setWrapText(true);
        bilgiler.setStyle("-fx-font-size:13px;-fx-text-fill:#31556B;");
        VBox sag=new VBox(10,ad,bilgiler,new FlowPane(8,8,yukle,kaldir));
        sag.setMinWidth(0);HBox.setHgrow(sag,Priority.ALWAYS);
        HBox icerik=new HBox(16,foto,sag);icerik.setAlignment(Pos.TOP_LEFT);icerik.setPadding(new Insets(18));
        icerik.setStyle("-fx-background-color:#F2F7FA;");
        d.getDialogPane().setContent(icerik);d.showAndWait();
    }

    private static void hata(Dialog<?> d,Exception e){
        Alert a=new Alert(Alert.AlertType.ERROR,e.getMessage(),ButtonType.OK);
        a.initOwner(d.getDialogPane().getScene().getWindow());a.setHeaderText("Fotoğraf işlemi yapılamadı");a.showAndWait();
    }
}

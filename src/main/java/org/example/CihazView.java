package org.example;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

public final class CihazView extends VBox {
    private final CihazYonetimi yonetim;
    private final YonetimFotograflari fotograflar;
    private final List<String> birimler;
    private final TableView<CihazKaydi> cihazTablo = new TableView<>(), bakimTablo = new TableView<>();
    private final TableView<CihazIslemi> gecmisTablo = new TableView<>();
    private final TextField arama = new TextField(), gecmisArama = new TextField();
    private final ComboBox<String> durumFiltre = new ComboBox<>(), birimFiltre = new ComboBox<>(),
            bakimFiltre = new ComboBox<>();
    private final Label toplam = new Label(), aktif = new Label(), arizali = new Label(),
            bakimda = new Label(), uyari = new Label(), mesaj = new Label();
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter ZAMAN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static void ac(Window sahip, Path dosya, List<String> birimler) {
        try {
            CihazView view = olustur(dosya,birimler);
            Dialog<Void> d = new Dialog<>();
            if(sahip!=null) d.initOwner(sahip);
            d.setTitle("DC MEDICA | Cihaz ve Ekipman Yönetimi");
            d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            d.getDialogPane().setContent(view);
            d.setResizable(true);
            d.getDialogPane().setPrefSize(sahip==null?1080:Math.max(760,Math.min(1200,sahip.getWidth()-70)),
                    sahip==null?680:Math.max(480,Math.min(760,sahip.getHeight()-100)));
            d.showAndWait();
        } catch(IOException e) {
            Alert a=new Alert(Alert.AlertType.ERROR,e.getMessage(),ButtonType.OK);
            if(sahip!=null) a.initOwner(sahip);
            a.setHeaderText("Cihaz verisi açılamadı"); a.showAndWait();
        }
    }

    static CihazView olustur(Path dosya,List<String> birimler) throws IOException {
        CihazYonetimi y=new CihazYonetimi(dosya);
        if(y.cihazlar().isEmpty()&&y.gecmis().isEmpty())y.ornekleriEkle();
        return new CihazView(y,birimler,dosya);
    }

    private CihazView(CihazYonetimi yonetim,List<String> birimler,Path dosya) {
        this.fotograflar=new YonetimFotograflari(dosya,"cihaz");
        this.yonetim=yonetim; this.birimler=List.copyOf(birimler);
        setSpacing(12);setPadding(new Insets(16));setStyle("-fx-background-color: #F2F7FA;");
        Label baslik=new Label("Cihaz ve Ekipman Yönetimi");
        baslik.setStyle("-fx-text-fill: white; -fx-font-size: 25px; -fx-font-weight: bold;");
        Label alt=new Label("Envanter, arıza takibi ve bakım planları");
        alt.setStyle("-fx-text-fill: #CDE3ED; -fx-font-size: 13px;");
        VBox banner=new VBox(5,baslik,alt);
        banner.setPadding(new Insets(15,20,15,20)); banner.setStyle("-fx-background-color:#103653; -fx-background-radius:12;");
        GridPane kartlar=new GridPane();kartlar.setHgap(9);
        List<VBox> kartListesi=List.of(kart("Toplam cihaz",toplam,"#103653"),kart("Aktif",aktif,"#16805D"),
                kart("Arızalı",arizali,"#B83232"),kart("Bakımda",bakimda,"#0076A8"),kart("Bakım uyarısı",uyari,"#9D7409"));
        for(int i=0;i<kartListesi.size();i++) {
            ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(20);c.setMinWidth(0);c.setHgrow(Priority.ALWAYS);
            kartlar.getColumnConstraints().add(c);kartlar.add(kartListesi.get(i),i,0);
        }
        TabPane tab=new TabPane(new Tab("Cihaz envanteri",cihazAlani()),
                new Tab("Bakım takvimi",bakimAlani()),new Tab("İşlem geçmişi",gecmisAlani()));
        tab.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);VBox.setVgrow(tab,Priority.ALWAYS);
        Button csv=buton("Tüm kayıtları CSV",false);csv.setOnAction(e->csv());
        Button ornek=buton("Örnek cihaz ekle",false);
        ornek.setOnAction(e->{try {
            int sayi=yonetim.ornekleriEkle();yenile();
            mesaj.setText(sayi==0?"Örnek cihazlar zaten kayıtlı.":sayi+" örnek cihaz eklendi.");
        }catch(IOException ex){hata(ex);}});
        mesaj.setWrapText(true);mesaj.setStyle("-fx-text-fill:#16805D;-fx-font-size:12px;");
        getChildren().addAll(banner,kartlar,tab,new FlowPane(8,8,csv,ornek),mesaj);
        yenile();
    }

    private VBox cihazAlani(){
        arama.setPromptText("Cihaz adı, kodu veya seri no ara");arama.setPrefWidth(275);
        durumFiltre.getItems().add("Tüm durumlar");
        for(var d:CihazKaydi.Durum.values()) durumFiltre.getItems().add(d.toString());
        durumFiltre.setValue("Tüm durumlar");birimFiltre.getItems().add("Tüm birimler");
        birimFiltre.setValue("Tüm birimler");
        arama.textProperty().addListener((o,a,b)->cihazFiltrele());
        durumFiltre.valueProperty().addListener((o,a,b)->cihazFiltrele());
        birimFiltre.valueProperty().addListener((o,a,b)->cihazFiltrele());
        tabloAyarla(cihazTablo,"Cihaz bulunamadı.");
        cihazTablo.setFixedCellSize(50);
        cihazTablo.getColumns().addAll(fotograflar.fotografSutunu(CihazKaydi::kod),sutun("Kod",CihazKaydi::kod,85),sutun("Cihaz",CihazKaydi::ad,170),
                sutun("Seri no",CihazKaydi::seriNo,135),sutun("Birim",CihazKaydi::birim,135),
                durumSutunu(),sutun("Son bakım",c->tarih(c.sonBakim()),91),
                sutun("Sonraki bakım",c->tarih(c.sonrakiBakim()),105),sutun("Bakım uyarısı",CihazKaydi::bakimDurumu,105));
        Button yeni=buton("Yeni cihaz",true), duzenle=buton("Düzenle",false),
                ariza=buton("Arıza bildir",false), baslat=buton("Bakımı başlat",true),
                tamamla=buton("Bakımı tamamla",true), planla=buton("Bakım planla",false),
                disi=buton("Hizmet dışı",false);
        Button detay=buton("Fotoğraf / Detay",false);
        detay.disableProperty().bind(cihazTablo.getSelectionModel().selectedItemProperty().isNull());
        detay.setOnAction(e->detayAc(secili()));
        cihazTablo.setRowFactory(t->{
            TableRow<CihazKaydi> row=new TableRow<>();
            row.setOnMouseClicked(e->{if(e.getClickCount()==2&&!row.isEmpty())detayAc(row.getItem());});
            return row;
        });
        yeni.setOnAction(e->cihazFormu(null));duzenle.setOnAction(e->cihazFormu(secili()));
        ariza.setOnAction(e->islemFormu(secili(),"Arıza bildirimi",false,yonetim::arizaBildir,null));
        baslat.setOnAction(e->islemFormu(secili(),"Bakım başlat",false,yonetim::bakimBaslat,null));
        tamamla.setOnAction(e->islemFormu(secili(),"Bakım tamamla",true,null,yonetim::bakimTamamla));
        planla.setOnAction(e->islemFormu(secili(),"Bakım planla",true,null,yonetim::bakimPlanla));
        disi.setOnAction(e->islemFormu(secili(),"Hizmet dışına al",false,yonetim::hizmetDisi,null));
        Runnable butonDurumlari=()->{
            CihazKaydi c=secili();var d=c==null?null:c.durum();
            boolean kullanilir=c!=null&&d!=CihazKaydi.Durum.HIZMET_DISI;
            duzenle.setDisable(!kullanilir);ariza.setDisable(d!=CihazKaydi.Durum.AKTIF);
            baslat.setDisable(d!=CihazKaydi.Durum.AKTIF&&d!=CihazKaydi.Durum.ARIZALI);
            tamamla.setDisable(d!=CihazKaydi.Durum.BAKIMDA);
            planla.setDisable(!kullanilir);disi.setDisable(!kullanilir);
        };
        cihazTablo.getSelectionModel().selectedItemProperty().addListener((o,a,b)->butonDurumlari.run());
        butonDurumlari.run();
        VBox v=new VBox(10,new FlowPane(8,8,arama,durumFiltre,birimFiltre),cihazTablo,
                new FlowPane(8,8,yeni,duzenle,ariza,baslat,tamamla,planla,disi,detay));
        v.setPadding(new Insets(10));VBox.setVgrow(cihazTablo,Priority.ALWAYS);return v;
    }

    private VBox bakimAlani(){
        bakimFiltre.getItems().setAll("Tüm bakım planları","Gecikmiş","30 gün içinde","Planlandı");
        bakimFiltre.setValue("Tüm bakım planları");
        bakimFiltre.valueProperty().addListener((o,a,b)->bakimFiltrele());
        tabloAyarla(bakimTablo,"Filtreye uygun bakım planı yok.");
        bakimTablo.getColumns().addAll(sutun("Kod",CihazKaydi::kod,90),sutun("Cihaz",CihazKaydi::ad,185),
                sutun("Birim",CihazKaydi::birim,150),durumSutunu(),
                sutun("Son bakım",c->tarih(c.sonBakim()),110),sutun("Planlanan tarih",c->tarih(c.sonrakiBakim()),125),
                sutun("Kalan gün",c->java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(),c.sonrakiBakim()),100),
                sutun("Bakım uyarısı",CihazKaydi::bakimDurumu,115));
        Button plan=buton("Seçili cihazın bakımını planla",true);
        plan.disableProperty().bind(bakimTablo.getSelectionModel().selectedItemProperty().isNull());
        plan.setOnAction(e->islemFormu(bakimTablo.getSelectionModel().getSelectedItem(),"Bakım planla",true,null,yonetim::bakimPlanla));
        Label ac=new Label("Bakım planları tarihe göre sıralanır. Negatif kalan gün, gecikmiş bakımı ifade eder.");
        ac.setWrapText(true);ac.setStyle("-fx-text-fill:#557283;");
        VBox v=new VBox(10,ac,new FlowPane(8,8,bakimFiltre,plan),bakimTablo);
        v.setPadding(new Insets(10));VBox.setVgrow(bakimTablo,Priority.ALWAYS);return v;
    }

    private VBox gecmisAlani(){
        gecmisArama.setPromptText("Cihaz, birim, işlem veya açıklama ara");gecmisArama.setPrefWidth(330);
        gecmisArama.textProperty().addListener((o,a,b)->gecmisFiltrele());
        tabloAyarla(gecmisTablo,"İşlem kaydı bulunamadı.");
        gecmisTablo.getColumns().addAll(sutun("Tarih / saat",h->h.zaman().format(ZAMAN),140),
                sutun("Kod",CihazIslemi::kod,85),sutun("Cihaz",CihazIslemi::ad,135),sutun("Birim",CihazIslemi::birim,110),
                sutun("İşlem",CihazIslemi::islem,135),sutun("Önceki",CihazIslemi::onceki,90),
                sutun("Sonraki",CihazIslemi::sonraki,90),sutun("Açıklama",CihazIslemi::aciklama,200));
        gecmisTablo.setRowFactory(t->{
            TableRow<CihazIslemi> r=new TableRow<>();
            r.setOnMouseClicked(e->{if(e.getClickCount()==2&&!r.isEmpty()){
                var h=r.getItem();uyari(Alert.AlertType.INFORMATION,h.islem(),
                        h.zaman().format(ZAMAN)+" | "+h.kod()+" — "+h.ad()+"\n"+h.birim()
                                +"\n"+h.onceki()+" → "+h.sonraki()+"\n"+h.aciklama()).showAndWait();
            }});return r;
        });
        VBox v=new VBox(10,gecmisArama,gecmisTablo);
        v.setPadding(new Insets(10));VBox.setVgrow(gecmisTablo,Priority.ALWAYS);return v;
    }

    private void yenile(){
        var l=yonetim.cihazlar();
        toplam.setText(Integer.toString(l.size()));
        aktif.setText(Long.toString(l.stream().filter(c->c.durum()==CihazKaydi.Durum.AKTIF).count()));
        arizali.setText(Long.toString(l.stream().filter(c->c.durum()==CihazKaydi.Durum.ARIZALI).count()));
        bakimda.setText(Long.toString(l.stream().filter(c->c.durum()==CihazKaydi.Durum.BAKIMDA).count()));
        uyari.setText(Long.toString(l.stream().filter(c->c.gecikmis()||c.yaklasan()).count()));
        String eski=birimFiltre.getValue();
        var b=new LinkedHashSet<String>();b.add("Tüm birimler");b.addAll(birimler);
        l.forEach(c->b.add(c.birim()));birimFiltre.getItems().setAll(b);
        birimFiltre.setValue(b.contains(eski)?eski:"Tüm birimler");
        cihazFiltrele();bakimFiltrele();gecmisFiltrele();
    }

    private void cihazFiltrele(){
        String q=kucuk(arama.getText());String d=durumFiltre.getValue(),b=birimFiltre.getValue();
        cihazTablo.getItems().setAll(yonetim.cihazlar().stream()
                .filter(c->kucuk(c.kod()+" "+c.ad()+" "+c.seriNo()).contains(q))
                .filter(c->d==null||d.equals("Tüm durumlar")||c.durum().toString().equals(d))
                .filter(c->b==null||b.equals("Tüm birimler")||c.birim().equals(b)).toList());
    }
    private void bakimFiltrele(){
        String f=bakimFiltre.getValue();
        bakimTablo.getItems().setAll(yonetim.cihazlar().stream().filter(c->c.durum()!=CihazKaydi.Durum.HIZMET_DISI)
                .filter(c->f==null||f.equals("Tüm bakım planları")||c.bakimDurumu().equals(f))
                .sorted(Comparator.comparing(CihazKaydi::sonrakiBakim)).toList());
    }
    private void gecmisFiltrele(){
        String q=kucuk(gecmisArama.getText());
        gecmisTablo.getItems().setAll(yonetim.gecmis().stream()
                .filter(h->kucuk(h.kod()+" "+h.ad()+" "+h.birim()+" "+h.islem()+" "+h.aciklama()).contains(q))
                .sorted(Comparator.comparing(CihazIslemi::zaman).reversed()).toList());
    }
    private static String kucuk(String s){return s.strip().toLowerCase(Locale.forLanguageTag("tr-TR"));}
    private static String tarih(LocalDate d){return d==null?"—":d.format(TARIH);}
    private CihazKaydi secili(){return cihazTablo.getSelectionModel().getSelectedItem();}

    private void detayAc(CihazKaydi c){
        if(c==null)return;
        fotograflar.detayAc(getScene().getWindow(),c.kod(),c.ad(),
                "Cihaz kodu: "+c.kod()+"\nSeri numarası: "+c.seriNo()+"\nBirim: "+c.birim()
                +"\nDurum: "+c.durum()+"\nSon bakım: "+tarih(c.sonBakim())
                +"\nPlanlanan bakım: "+tarih(c.sonrakiBakim())+"\nBakım durumu: "+c.bakimDurumu(),
                cihazTablo::refresh);
    }

    private void cihazFormu(CihazKaydi eski){
        Dialog<ButtonType> d=form(eski==null?"Yeni cihaz kaydı":"Cihaz bilgilerini düzenle");
        TextField kod=new TextField(eski==null?"":eski.kod()),ad=new TextField(eski==null?"":eski.ad()),
                seri=new TextField(eski==null?"":eski.seriNo());
        ComboBox<String> birim=new ComboBox<>();birim.getItems().setAll(birimler);
        birim.setPromptText("Birim seçin");if(eski!=null) birim.setValue(eski.birim());
        DatePicker son=new DatePicker(),sonraki=new DatePicker();son.setEditable(false);sonraki.setEditable(false);
        GridPane g=izgara();satir(g,0,"Cihaz kodu",kod);satir(g,1,"Cihaz adı",ad);satir(g,2,"Seri numarası",seri);
        satir(g,3,"Sorumlu birim",birim);
        if(eski==null){
            Button temizle=buton("Belirtilmedi",false);temizle.setOnAction(e->son.setValue(null));
            satir(g,4,"Son bakım (isteğe bağlı)",new HBox(8,son,temizle));
            satir(g,5,"Planlanan bakım",sonraki);
        }else kod.setDisable(true);
        d.getDialogPane().setContent(g);
        onay(d,()->{if(eski==null)yonetim.ekle(new CihazKaydi(kod.getText(),ad.getText(),seri.getText(),
                birim.getValue(),son.getValue(),sonraki.getValue(),CihazKaydi.Durum.AKTIF));
            else yonetim.duzenle(eski.kod(),ad.getText(),seri.getText(),birim.getValue());});
    }

    @FunctionalInterface interface NotIslem{void yap(String kod,String not)throws IOException;}
    @FunctionalInterface interface TarihIslem{void yap(String kod,LocalDate tarih,String not)throws IOException;}
    private void islemFormu(CihazKaydi c,String baslik,boolean tarihli,NotIslem notIslem,TarihIslem tarihIslem){
        if(c==null)return;
        Dialog<ButtonType> d=form(baslik);
        GridPane g=izgara();satir(g,0,"Cihaz",new Label(c.kod()+" — "+c.ad()));
        satir(g,1,"Mevcut durum",new Label(c.durum().toString()));
        TextArea not=new TextArea();not.setPrefRowCount(3);not.setWrapText(true);not.setPromptText("İşlem açıklamasını yazın");
        satir(g,2,"Açıklama",not);
        DatePicker tarih=new DatePicker();tarih.setEditable(false);
        if(tarihli)satir(g,3,"Sonraki bakım tarihi",tarih);
        d.getDialogPane().setContent(g);
        onay(d,()->{if(tarihli)tarihIslem.yap(c.kod(),tarih.getValue(),not.getText());else notIslem.yap(c.kod(),not.getText());});
    }

    private <T> void tabloAyarla(TableView<T> t,String bos){
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);t.setMinHeight(205);t.setPlaceholder(new Label(bos));
    }
    private static <T,V> TableColumn<T,V> sutun(String ad,Function<T,V> f,double w){
        TableColumn<T,V> c=new TableColumn<>(ad);c.setCellValueFactory(p->new ReadOnlyObjectWrapper<>(f.apply(p.getValue())));
        c.setPrefWidth(w);return c;
    }
    private TableColumn<CihazKaydi,String> durumSutunu(){
        var col=sutun("Durum",(CihazKaydi c)->c.durum().toString(),100);
        col.setCellFactory(t->new TableCell<>(){
            @Override protected void updateItem(String s,boolean bos){
                super.updateItem(s,bos);setText(bos?null:s);
                setStyle(bos||s==null?"":"-fx-font-weight:bold;-fx-text-fill:"+
                        switch(s){case "Aktif"->"#16805D";case "Arızalı"->"#B83232";case "Bakımda"->"#0076A8";default->"#60788B";}+";");
            }});
        return col;
    }

    private static Button buton(String s,boolean ana){
        Button b=new Button(s);b.setStyle(ana?"-fx-background-color:#103653;-fx-text-fill:white;-fx-background-radius:7;-fx-padding:9 12;"
                :"-fx-background-color:white;-fx-text-fill:#103653;-fx-border-color:#B18B45;-fx-border-radius:7;-fx-background-radius:7;-fx-padding:9 12;");return b;
    }
    private static VBox kart(String ad,Label deger,String renk){
        Label l=new Label(ad);l.setWrapText(true);l.setStyle("-fx-text-fill:#557283;-fx-font-size:13px;");
        deger.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:"+renk+";");
        VBox v=new VBox(5,deger,l);v.setPadding(new Insets(12));v.setMinWidth(0);
        v.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-radius:10;-fx-border-color:#DCE7EE;");return v;
    }
    private Dialog<ButtonType> form(String baslik){
        Dialog<ButtonType> d=new Dialog<>();d.initOwner(getScene().getWindow());d.setTitle("DC MEDICA | "+baslik);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);d.getDialogPane().setPrefWidth(555);return d;
    }
    private static GridPane izgara(){
        GridPane g=new GridPane();g.setPadding(new Insets(16));g.setHgap(12);g.setVgap(10);
        ColumnConstraints a=new ColumnConstraints();a.setPercentWidth(40);
        ColumnConstraints b=new ColumnConstraints();b.setPercentWidth(60);b.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(a,b);return g;
    }
    private static void satir(GridPane g,int r,String ad,Node n){
        Label l=new Label(ad);l.setWrapText(true);g.add(l,0,r);g.add(n,1,r);GridPane.setHgrow(n,Priority.ALWAYS);
    }
    @FunctionalInterface private interface Islem{void yap()throws IOException;}
    private void onay(Dialog<ButtonType> d,Islem islem){
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try{islem.yap();yenile();mesaj.setText("İşlem tamamlandı ve kaydedildi.");}
            catch(IOException|IllegalArgumentException ex){e.consume();Alert a=new Alert(Alert.AlertType.ERROR,ex.getMessage(),ButtonType.OK);
                a.initOwner(d.getDialogPane().getScene().getWindow());a.setHeaderText("İşlem yapılamadı");a.showAndWait();}
        });d.showAndWait();
    }
    private Alert uyari(Alert.AlertType t,String baslik,String metin){
        Alert a=new Alert(t,metin,ButtonType.OK);a.initOwner(getScene().getWindow());a.setHeaderText(baslik);return a;
    }
    private void hata(Exception e){uyari(Alert.AlertType.ERROR,"İşlem yapılamadı",e.getMessage()).showAndWait();}
    private void csv(){
        FileChooser c=new FileChooser();c.setTitle("Cihaz raporunu kaydet");
        c.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV","*.csv"));
        c.setInitialFileName("DC_MEDICA_Cihazlar_"+LocalDate.now()+".csv");
        var f=c.showSaveDialog(getScene().getWindow());if(f==null)return;
        try{
            StringBuilder b=new StringBuilder("\uFEFF");satirCsv(b,"CİHAZ ENVANTERİ");
            satirCsv(b,"Kod","Cihaz","Seri","Birim","Durum","Son bakım","Sonraki bakım","Bakım uyarısı");
            for(var x:yonetim.cihazlar())satirCsv(b,x.kod(),x.ad(),x.seriNo(),x.birim(),x.durum().toString(),tarih(x.sonBakim()),tarih(x.sonrakiBakim()),x.bakimDurumu());
            b.append("\r\n");satirCsv(b,"İŞLEM GEÇMİŞİ");satirCsv(b,"Tarih","Kod","Cihaz","Birim","İşlem","Önceki","Sonraki","Açıklama");
            for(var x:yonetim.gecmis())satirCsv(b,x.zaman().format(ZAMAN),x.kod(),x.ad(),x.birim(),x.islem(),x.onceki(),x.sonraki(),x.aciklama());
            Files.writeString(f.toPath(),b.toString(),StandardCharsets.UTF_8);mesaj.setText("Cihaz raporu kaydedildi.");
        }catch(IOException e){hata(e);}
    }
    private static void satirCsv(StringBuilder b,String... v){
        for(int i=0;i<v.length;i++){if(i>0)b.append(';');String s=v[i];
            String t=s.stripLeading();if(!t.isEmpty()&&"=+-@".indexOf(t.charAt(0))>=0)s="'"+s;
            b.append('"').append(s.replace("\"", "\"\"")).append('"');}
        b.append("\r\n");
    }
}

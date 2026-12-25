package org.example;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.*;

public final class MemnuniyetView extends VBox {
    private final MemnuniyetYonetimi yonetim;
    private final Supplier<List<Hasta>> hastaKaynagi;
    private final List<String> birimler;
    private final List<Doktor> doktorlar;
    private final String doktorBilgisi;
    private static final List<String> ORNEK_HASTALAR=List.of("Ada Yalın","Deniz Arın","Ekin Işık","Duru Yel","Atlas Eren","Yağmur Ergin",
            "İdil Akın","Emir Özen","Selin Yurt","Umut Acar","Nilay Güneş","Mert Irmak");
    private static final List<String> ORNEK_DOKTORLAR=List.of("Dr. Sarp Ay","Dr. Ela Sönmez","Dr. Nehir Alın",
            "Dr. Sarp Ay","Dr. Eylül Erim","Dr. Bora Yıldız","Dr. Ela Sönmez","Dr. Nehir Alın",
            "Dr. Sarp Ay","Dr. Bora Yıldız","Dr. Eylül Erim","Dr. Sarp Ay");
    private final TableView<GeriBildirimKaydi> tablo=new TableView<>();
    private final TableView<MemnuniyetYonetimi.BirimOzeti> birimTablo=new TableView<>();
    private final TableView<GeriBildirimIslemi> gecmisTablo=new TableView<>();
    private final TextField arama=new TextField(),gecmisArama=new TextField();
    private final ComboBox<String> turFiltre=new ComboBox<>(),durumFiltre=new ComboBox<>(),birimFiltre=new ComboBox<>();
    private final CheckBox ornekDahil=new CheckBox("Kurgusal kayıtları göster");
    private final Label toplam=new Label(),ortalama=new Label(),acik=new Label(),cozulen=new Label(),mesaj=new Label();
    private final VBox puanDagilimi=new VBox(8);
    private static final DateTimeFormatter TARIH=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static void ac(Window sahip,Path dosya,Supplier<List<Hasta>> hastalar,List<String> birimler){
        try{
            MemnuniyetView view = olustur(dosya,hastalar,birimler);
            Dialog<Void> d=new Dialog<>();if(sahip!=null)d.initOwner(sahip);
            d.setTitle("DC MEDICA | Hasta Memnuniyeti ve Şikâyetler");
            d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);d.getDialogPane().setContent(view);d.setResizable(true);
            d.getDialogPane().setPrefSize(sahip==null?1100:Math.max(760,Math.min(1200,sahip.getWidth()-70)),
                    sahip==null?690:Math.max(480,Math.min(760,sahip.getHeight()-100)));
            d.showAndWait();
        }catch(IOException e){
            Alert a=new Alert(Alert.AlertType.ERROR,e.getMessage(),ButtonType.OK);
            if(sahip!=null)a.initOwner(sahip);a.setHeaderText("Memnuniyet verisi açılamadı");a.showAndWait();
        }
    }

    static MemnuniyetView olustur(Path dosya,Supplier<List<Hasta>> hastalar,List<String> birimler)throws IOException {
        var y=new MemnuniyetYonetimi(dosya);
        if(y.kayitlar().isEmpty()&&y.gecmis().isEmpty())y.ornekleriEkle();
        return new MemnuniyetView(y,hastalar,birimler);
    }

    private MemnuniyetView(MemnuniyetYonetimi yonetim,Supplier<List<Hasta>> hastaKaynagi,List<String> birimler){
        this.yonetim=yonetim;this.hastaKaynagi=hastaKaynagi;this.birimler=List.copyOf(birimler);
        // Ortak personel dosyası yalnızca okunur; personel kayıtları değiştirilmez.
        List<Doktor> kadro=List.of();
        String bilgi="";
        try{
            kadro=new PersonelDosyaYonetimi().yukle().orElse(List.of()).stream()
                    .map(PersonelDosyaYonetimi.Kayit::personel).filter(Doktor.class::isInstance)
                    .map(Doktor.class::cast).sorted(Comparator.comparing(Doktor::getAdSoyad)).toList();
            if(kadro.isEmpty())bilgi="Doktor listesi boş. Doktor ve Personel ekranını açıp bu paneli yeniden açın.";
        }catch(IOException ex){bilgi="Kaydedilmiş doktor listesi okunamadı. Doktor seçimi şu an kullanılamıyor.";}
        doktorlar=kadro;doktorBilgisi=bilgi;
        setSpacing(12);setPadding(new Insets(16));setStyle("-fx-background-color:#F2F7FA;");
        Label baslik=new Label("Hasta Memnuniyeti ve Şikâyet Yönetimi");
        baslik.setStyle("-fx-text-fill:white;-fx-font-size:24px;-fx-font-weight:bold;");
        Label alt=new Label("Hasta geri bildirimleri, çözüm süreçleri ve birim performansı");
        alt.setStyle("-fx-text-fill:#CDE3ED;-fx-font-size:13px;");alt.setWrapText(true);
        VBox ust=new VBox(5,baslik,alt);
        ust.setPadding(new Insets(15,20,15,20));ust.setStyle("-fx-background-color:#103653;-fx-background-radius:12;");
        GridPane ozet=new GridPane();ozet.setHgap(9);
        List<VBox> kartlar=List.of(kart("Geri bildirim",toplam,"#103653"),
                kart("Ort. memnuniyet / 5",ortalama,"#B18B45"),
                kart("Açık şikâyet",acik,"#B83232"),kart("Çözülen şikâyet",cozulen,"#16805D"));
        for(int i=0;i<kartlar.size();i++){ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(25);
            c.setMinWidth(0);c.setHgrow(Priority.ALWAYS);ozet.getColumnConstraints().add(c);ozet.add(kartlar.get(i),i,0);}
        ornekDahil.setSelected(true);
        TabPane tab=new TabPane(new Tab("Geri bildirimler",kayitAlani()),new Tab("Birim analizi",analizAlani()),
                new Tab("İşlem geçmişi",gecmisAlani()));
        tab.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);VBox.setVgrow(tab,Priority.ALWAYS);
        ornekDahil.selectedProperty().addListener((o,a,b)->yenile());
        Button csv=buton("Birim özetini CSV",false);csv.setOnAction(e->csv());
        Button ornek=buton("Kurgusal kayıtları yükle",false);ornek.setOnAction(e->{
            try{int n=yonetim.ornekleriEkle();ornekDahil.setSelected(true);yenile();
                mesaj.setText(n==0?"Kurgusal kayıtlar zaten mevcut.":n+" kurgusal örnek kayıt eklendi.");}
            catch(IOException ex){hata(ex);}
        });
        mesaj.setWrapText(true);mesaj.setStyle("-fx-text-fill:#16805D;-fx-font-size:12px;");
        getChildren().addAll(ust,ozet,new FlowPane(8,8,ornekDahil,new Label("Gri satırlar kurgusal; gerçek hasta veya doktora bağlı değildir.")),tab,new FlowPane(8,8,csv,ornek),mesaj);
        yenile();
    }

    private VBox kayitAlani(){
        arama.setPromptText("Hasta, doktor, konu veya birim ara");arama.setPrefWidth(275);
        turFiltre.getItems().add("Tüm türler");
        for(var t:GeriBildirimKaydi.Tur.values())turFiltre.getItems().add(t.toString());
        turFiltre.setValue("Tüm türler");
        durumFiltre.getItems().add("Tüm durumlar");
        for(var d:GeriBildirimKaydi.Durum.values())durumFiltre.getItems().add(d.toString());
        durumFiltre.setValue("Tüm durumlar");
        birimFiltre.getItems().add("Tüm birimler");birimFiltre.setValue("Tüm birimler");
        arama.textProperty().addListener((o,a,b)->filtrele());
        turFiltre.valueProperty().addListener((o,a,b)->filtrele());
        durumFiltre.valueProperty().addListener((o,a,b)->filtrele());
        birimFiltre.valueProperty().addListener((o,a,b)->filtrele());
        tabloAyarla(tablo,"Filtreye uygun geri bildirim yok.");
        tablo.getColumns().addAll(sutun("Kayıt no",GeriBildirimKaydi::no,100),
                sutun("Tarih",g->g.zaman().format(TARIH),126),
                sutun("Hasta",this::hastaGoster,150),sutun("Doktor",this::doktorGoster,155),sutun("Birim",GeriBildirimKaydi::birim,120),
                sutun("Tür",g->g.tur().toString(),105),sutun("Konu",GeriBildirimKaydi::konu,160),
                puanSutunu(),durumSutunu());
        tablo.setRowFactory(t->{TableRow<GeriBildirimKaydi> r=new TableRow<>(){
            @Override protected void updateItem(GeriBildirimKaydi g,boolean bos){
                super.updateItem(g,bos);
                boolean kurgu=!bos&&g!=null&&g.ornek();
                setStyle(kurgu?"-fx-background-color:#E8EDF1;":"");
                setTooltip(kurgu?new Tooltip("Kurgusal gösterim — gerçek hasta/doktor kaydı değil"):null);
            }
        };r.setOnMouseClicked(e->{
            if(e.getClickCount()==2&&!r.isEmpty())detay(r.getItem());});return r;});
        Button yeni=buton("Yeni geri bildirim",true), detay=buton("Detay",false),
                yonlendir=buton("Birime yönlendir",false), incele=buton("İncelemeye al",true),
                coz=buton("Çözüldü olarak işaretle",true), ac=buton("Yeniden aç",false);
        yeni.setOnAction(e->kayitFormu());detay.setOnAction(e->detay(secili()));
        yonlendir.setOnAction(e->islemFormu(secili(),"Birime yönlendir",true,null));
        incele.setOnAction(e->islemFormu(secili(),"İncelemeye al",false,yonetim::incelemeyeAl));
        coz.setOnAction(e->islemFormu(secili(),"Şikâyeti çöz",false,yonetim::coz));
        ac.setOnAction(e->islemFormu(secili(),"Şikâyeti yeniden aç",false,yonetim::yenidenAc));
        Runnable durum=()->{
            var g=secili();boolean sikayet=g!=null&&g.tur()==GeriBildirimKaydi.Tur.SIKAYET;
            detay.setDisable(g==null);yonlendir.setDisable(!sikayet||!g.acikSikayet());
            incele.setDisable(!sikayet||g.durum()!=GeriBildirimKaydi.Durum.BEKLIYOR);
            coz.setDisable(!sikayet||g.durum()!=GeriBildirimKaydi.Durum.INCELENIYOR);
            ac.setDisable(!sikayet||g.durum()!=GeriBildirimKaydi.Durum.COZULDU);
        };
        tablo.getSelectionModel().selectedItemProperty().addListener((o,a,b)->durum.run());durum.run();
        VBox v=new VBox(10,new FlowPane(8,8,arama,turFiltre,durumFiltre,birimFiltre),tablo,
                new FlowPane(8,8,yeni,detay,yonlendir,incele,coz,ac));
        v.setPadding(new Insets(10));VBox.setVgrow(tablo,Priority.ALWAYS);return v;
    }

    private VBox analizAlani(){
        tabloAyarla(birimTablo,"Birim verisi bulunamadı.");
        birimTablo.getColumns().addAll(sutun("Birim",MemnuniyetYonetimi.BirimOzeti::birim,170),
                sutun("Geri bildirim",MemnuniyetYonetimi.BirimOzeti::toplam,100),
                sutun("Puanlı kayıt",MemnuniyetYonetimi.BirimOzeti::puanli,95),
                sutun("Ortalama / 5",b->b.puanli()==0?"—":String.format(Locale.forLanguageTag("tr-TR"),"%.2f",b.ortalama()),110),
                sutun("Açık şikâyet",MemnuniyetYonetimi.BirimOzeti::acik,105),
                sutun("Çözüldü",MemnuniyetYonetimi.BirimOzeti::cozuldu,90));
        Label baslik=new Label("Puan dağılımı");baslik.setStyle("-fx-font-size:17px;-fx-font-weight:bold;-fx-text-fill:#103653;");
        puanDagilimi.setPadding(new Insets(10));puanDagilimi.setStyle("-fx-background-color:white;-fx-background-radius:10;");
        Label alt=new Label("Ortalama hesaplanırken puan verilmemiş kayıtlar hariç tutulur. Kurgusal kayıt seçimi hem analizi hem CSV raporunu etkiler.");
        alt.setWrapText(true);alt.setStyle("-fx-text-fill:#557283;");
        VBox v=new VBox(10,alt,birimTablo,baslik,puanDagilimi);
        v.setPadding(new Insets(10));VBox.setVgrow(birimTablo,Priority.ALWAYS);
        ScrollPane sp=new ScrollPane(v);sp.setFitToWidth(true);sp.setFitToHeight(true);sp.setPannable(true);
        VBox wrap=new VBox(sp);VBox.setVgrow(sp,Priority.ALWAYS);return wrap;
    }

    private VBox gecmisAlani(){
        gecmisArama.setPromptText("Kayıt no, işlem, birim veya açıklama ara");gecmisArama.setPrefWidth(345);
        gecmisArama.textProperty().addListener((o,a,b)->gecmisFiltrele());
        tabloAyarla(gecmisTablo,"İşlem bulunamadı.");
        gecmisTablo.getColumns().addAll(sutun("Tarih",h->h.zaman().format(TARIH),128),
                sutun("Kayıt no",GeriBildirimIslemi::kayitNo,100),sutun("İşlem",GeriBildirimIslemi::islem,145),
                sutun("Önceki",GeriBildirimIslemi::onceki,95),sutun("Sonraki",GeriBildirimIslemi::sonraki,95),
                sutun("Birim",GeriBildirimIslemi::birim,110),sutun("Açıklama",GeriBildirimIslemi::aciklama,220));
        gecmisTablo.setRowFactory(t->{TableRow<GeriBildirimIslemi> r=new TableRow<>();r.setOnMouseClicked(e->{
            if(e.getClickCount()==2&&!r.isEmpty()){var h=r.getItem();
                uyari(Alert.AlertType.INFORMATION,h.islem(),h.zaman().format(TARIH)+" | "+h.kayitNo()
                        +"\n"+h.birim()+"\n"+h.onceki()+" → "+h.sonraki()+"\n"+h.aciklama()).showAndWait();}
        });return r;});
        VBox v=new VBox(10,gecmisArama,gecmisTablo);v.setPadding(new Insets(10));VBox.setVgrow(gecmisTablo,Priority.ALWAYS);return v;
    }

    private List<GeriBildirimKaydi> kapsam(){
        return yonetim.kayitlar().stream().filter(g->ornekDahil.isSelected()||!g.ornek()).toList();
    }

    private void yenile(){
        var l=kapsam();long puanli=l.stream().filter(g->g.puan()>0).count();
        toplam.setText(Integer.toString(l.size()));
        ortalama.setText(puanli==0?"—":String.format(Locale.forLanguageTag("tr-TR"),"%.1f",l.stream()
                .filter(g->g.puan()>0).mapToInt(GeriBildirimKaydi::puan).average().orElse(0)));
        acik.setText(Long.toString(l.stream().filter(GeriBildirimKaydi::acikSikayet).count()));
        cozulen.setText(Long.toString(l.stream().filter(g->g.durum()==GeriBildirimKaydi.Durum.COZULDU).count()));
        String onceki=birimFiltre.getValue();Set<String> birimSet=new LinkedHashSet<>();
        birimSet.add("Tüm birimler");birimSet.addAll(birimler);l.forEach(g->birimSet.add(g.birim()));
        birimFiltre.getItems().setAll(birimSet);birimFiltre.setValue(birimSet.contains(onceki)?onceki:"Tüm birimler");
        birimTablo.getItems().setAll(MemnuniyetYonetimi.birimOzetleri(l));
        puanDagilimi.getChildren().clear();
        for(int p=5;p>=1;p--){
            final int puan=p;long n=l.stream().filter(g->g.puan()==puan).count();
            Label yildiz=new Label(p+" ★");yildiz.setMinWidth(42);yildiz.setStyle("-fx-text-fill:#9D7409;-fx-font-weight:bold;");
            ProgressBar bar=new ProgressBar(puanli==0?0:(double)n/puanli);bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent:#168B8B;");HBox.setHgrow(bar,Priority.ALWAYS);
            Label adet=new Label(n+" kayıt");adet.setMinWidth(72);
            HBox satir=new HBox(10,yildiz,bar,adet);satir.setAlignment(Pos.CENTER_LEFT);
            puanDagilimi.getChildren().add(satir);
        }
        filtrele();gecmisFiltrele();
    }
    private void filtrele(){
        String q=kucuk(arama.getText()),t=turFiltre.getValue(),d=durumFiltre.getValue(),b=birimFiltre.getValue();
        tablo.getItems().setAll(kapsam().stream()
                .filter(g->kucuk(g.no()+" "+hastaGoster(g)+" "+g.hastaNo()+" "+doktorGoster(g)+" "+g.doktorNo()+" "+g.konu()+" "+g.birim()).contains(q))
                .filter(g->t==null||t.equals("Tüm türler")||g.tur().toString().equals(t))
                .filter(g->d==null||d.equals("Tüm durumlar")||g.durum().toString().equals(d))
                .filter(g->b==null||b.equals("Tüm birimler")||g.birim().equals(b))
                .sorted(Comparator.comparing(GeriBildirimKaydi::zaman).reversed()).toList());
    }
    private void gecmisFiltrele(){
        String q=kucuk(gecmisArama.getText());Set<String> kapsamNo=new HashSet<>();
        kapsam().forEach(g->kapsamNo.add(g.no()));
        gecmisTablo.getItems().setAll(yonetim.gecmis().stream().filter(h->kapsamNo.contains(h.kayitNo()))
                .filter(h->kucuk(h.kayitNo()+" "+h.islem()+" "+h.birim()+" "+h.aciklama()).contains(q))
                .sorted(Comparator.comparing(GeriBildirimIslemi::zaman).reversed()).toList());
    }

    private String hastaGoster(GeriBildirimKaydi g){
        if(g.ornek())return ornekAd(g,ORNEK_HASTALAR);
        if(g.hastaNo().isBlank())return "Anonim";
        return hastaKaynagi.get().stream().filter(h->Objects.equals(h.getHastaNo(),g.hastaNo()))
                .map(Hasta::getAdSoyad).findFirst().orElse("Kayıt bulunamadı");
    }

    private String doktorGoster(GeriBildirimKaydi g){
        if(g.ornek())return ornekAd(g,ORNEK_DOKTORLAR);
        if(g.doktorNo().isBlank())return "Belirtilmedi";
        return doktorlar.stream().filter(d->Objects.equals(d.getPersonelNo(),g.doktorNo()))
                .map(Doktor::getDoktorUnvani).findFirst().orElse("Kayıt bulunamadı ("+g.doktorNo()+")");
    }

    private static String ornekAd(GeriBildirimKaydi g,List<String> adlar){
        try{
            int i=Integer.parseInt(g.no().substring("ORN-GB".length()))-1;
            if(i>=0&&i<adlar.size())return adlar.get(i);
        }catch(RuntimeException e){/* Eski veya tanınmayan örnek kayıt. */}
        return "Kurgusal kayıt";
    }

    private record HastaSecimi(String no,String ad){
        @Override public String toString(){return no.isBlank()?ad:ad+" ("+no+")";}
    }
    private void kayitFormu(){
        Dialog<ButtonType> d=form("Yeni geri bildirim");
        ComboBox<HastaSecimi> hasta=new ComboBox<>();hasta.setMaxWidth(Double.MAX_VALUE);
        HastaSecimi anonim=new HastaSecimi("","Anonim / hasta bağlantısı yok");
        List<HastaSecimi> secenekler=new ArrayList<>();
        secenekler.add(anonim);
        hastaKaynagi.get().stream().filter(h->h.getHastaNo()!=null&&!h.getHastaNo().isBlank())
                .map(h->new HastaSecimi(h.getHastaNo(),h.getAdSoyad()))
                .sorted(Comparator.comparing(HastaSecimi::ad)).forEach(secenekler::add);
        hasta.getItems().setAll(secenekler);hasta.setValue(anonim);
        TextField hastaAra=new TextField();hastaAra.setPromptText("Hasta adı veya numarası ara (isteğe bağlı)");
        hastaAra.textProperty().addListener((o,a,b)->{
            String q=kucuk(b);HastaSecimi secili=hasta.getValue();
            List<HastaSecimi> l=secenekler.stream().filter(h->h.no().isBlank()||kucuk(h.toString()).contains(q)).toList();
            hasta.getItems().setAll(l);hasta.setValue(l.contains(secili)?secili:anonim);
        });
        ComboBox<HastaSecimi> doktor=new ComboBox<>();doktor.setMaxWidth(Double.MAX_VALUE);
        HastaSecimi doktorsuz=new HastaSecimi("","Doktor belirtilmedi");
        doktor.getItems().add(doktorsuz);
        doktorlar.stream().filter(x->x.getPersonelNo()!=null&&!x.getPersonelNo().isBlank())
                .map(x->new HastaSecimi(x.getPersonelNo(),x.getDoktorUnvani()+" — "+x.getUzmanlikAlani()))
                .forEach(doktor.getItems()::add);
        doktor.setValue(doktorsuz);
        Label doktorNot=new Label(doktorBilgisi.isEmpty()?"İlgili doktoru seçebilirsiniz (isteğe bağlı).":doktorBilgisi);
        doktorNot.setWrapText(true);
        ComboBox<String> birim=new ComboBox<>();birim.getItems().setAll(birimler);birim.setPromptText("Birim seçin");
        ComboBox<GeriBildirimKaydi.Tur> tur=new ComboBox<>();tur.getItems().setAll(GeriBildirimKaydi.Tur.values());
        tur.setValue(GeriBildirimKaydi.Tur.DEGERLENDIRME);
        ComboBox<String> puan=new ComboBox<>();puan.getItems().setAll("Puan yok","★☆☆☆☆  1","★★☆☆☆  2","★★★☆☆  3","★★★★☆  4","★★★★★  5");
        puan.getSelectionModel().select(4);
        TextField konu=new TextField();konu.setPromptText("Örn. Personel iletişimi");
        TextArea aciklama=new TextArea();aciklama.setWrapText(true);aciklama.setPrefRowCount(4);aciklama.setPromptText("Geri bildirim açıklaması");
        GridPane g=izgara();satir(g,0,"Hasta seçimi",new VBox(6,hastaAra,hasta));satir(g,1,"İlgili doktor",new VBox(5,doktor,doktorNot));satir(g,2,"İlgili birim",birim);
        satir(g,3,"Tür",tur);satir(g,4,"Memnuniyet puanı",puan);satir(g,5,"Konu",konu);satir(g,6,"Açıklama",aciklama);
        d.getDialogPane().setContent(g);
        onay(d,()->{
            HastaSecimi h=hasta.getValue();if(h==null)throw new IllegalArgumentException("Hasta veya anonim seçeneğini seçin.");
            if(!h.no().isBlank()&&hastaKaynagi.get().stream().noneMatch(x->Objects.equals(x.getHastaNo(),h.no())))
                throw new IllegalArgumentException("Seçili hasta artık bulunamıyor; yeniden seçin.");
            HastaSecimi dr=doktor.getValue();
            yonetim.ekle(h.no(),dr==null?"":dr.no(),birim.getValue(),tur.getValue(),puan.getSelectionModel().getSelectedIndex(),konu.getText(),aciklama.getText());
        });
    }
    private void detay(GeriBildirimKaydi g){
        if(g==null)return;Dialog<Void> d=new Dialog<>();d.initOwner(getScene().getWindow());d.setTitle("Geri bildirim | "+g.no());
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);d.getDialogPane().setPrefWidth(620);
        Label baslik=new Label(g.konu());baslik.setWrapText(true);baslik.setStyle("-fx-font-size:21px;-fx-font-weight:bold;-fx-text-fill:#103653;");
        Label meta=new Label(g.zaman().format(TARIH)+" | Hasta: "+hastaGoster(g)+" | "+g.birim()+"\nDoktor: "+doktorGoster(g)
                +"\n"+g.tur()+" | "+(g.puan()==0?"Puan yok":"★".repeat(g.puan())+" ("+g.puan()+"/5)")+" | "+g.durum());
        if(g.ornek())meta.setText(meta.getText()+"\nKurgusal gösterim — gerçek hasta veya doktor bağlantısı yok.");
        meta.setWrapText(true);
        TextArea ac=new TextArea(g.aciklama());ac.setEditable(false);ac.setWrapText(true);ac.setPrefRowCount(4);
        VBox v=new VBox(12,baslik,meta,new Label("Geri bildirim açıklaması"),ac);
        if(!g.cozumNotu().isBlank()){TextArea cozum=new TextArea(g.cozumNotu());cozum.setEditable(false);cozum.setWrapText(true);
            cozum.setPrefRowCount(3);v.getChildren().addAll(new Label("Çözüm notu"),cozum);}
        v.setPadding(new Insets(15));d.getDialogPane().setContent(v);d.showAndWait();
    }

    @FunctionalInterface interface NotIslem{void yap(String no,String not)throws IOException;}
    private void islemFormu(GeriBildirimKaydi g,String baslik,boolean hedef,NotIslem islem){
        if(g==null)return;Dialog<ButtonType> d=form(baslik);GridPane grid=izgara();
        satir(grid,0,"Kayıt",new Label(g.no()+" — "+g.konu()));satir(grid,1,"Mevcut birim",new Label(g.birim()));
        ComboBox<String> birim=new ComboBox<>();birim.getItems().setAll(birimler.stream().filter(b->!b.equals(g.birim())).toList());birim.setPromptText("Yeni birim seçin");
        TextArea not=new TextArea();not.setWrapText(true);not.setPrefRowCount(4);
        if(hedef)satir(grid,2,"Hedef birim",birim);
        satir(grid,3,"İşlem açıklaması",not);
        d.getDialogPane().setContent(grid);onay(d,()->{if(hedef)yonetim.yonlendir(g.no(),birim.getValue(),not.getText());else islem.yap(g.no(),not.getText());});
    }

    private TableColumn<GeriBildirimKaydi,String> puanSutunu(){
        var c=sutun("Puan",(GeriBildirimKaydi g)->g.puan()==0?"—":"★".repeat(g.puan())+" "+g.puan(),94);
        c.setCellFactory(t->new TableCell<>(){@Override protected void updateItem(String s,boolean bos){
            super.updateItem(s,bos);setText(bos?null:s);setStyle(bos?"":"-fx-text-fill:#9D7409;-fx-font-weight:bold;");
        }});return c;
    }
    private TableColumn<GeriBildirimKaydi,String> durumSutunu(){
        var c=sutun("Durum",(GeriBildirimKaydi g)->g.durum().toString(),106);
        c.setCellFactory(t->new TableCell<>(){@Override protected void updateItem(String s,boolean bos){
            super.updateItem(s,bos);setText(bos?null:s);setStyle(bos||s==null?"":"-fx-font-weight:bold;-fx-text-fill:"+
                    switch(s){case "Çözüldü"->"#16805D";case "Bekliyor"->"#B83232";case "İnceleniyor"->"#9D7409";default->"#103653";}+";");
        }});return c;
    }
    private static <T>void tabloAyarla(TableView<T>t,String bos){
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);t.setMinHeight(160);t.setPlaceholder(new Label(bos));
    }
    private static <T,V>TableColumn<T,V> sutun(String ad,Function<T,V>f,double w){
        TableColumn<T,V>c=new TableColumn<>(ad);c.setCellValueFactory(p->new ReadOnlyObjectWrapper<>(f.apply(p.getValue())));
        c.setPrefWidth(w);return c;
    }
    private static String kucuk(String s){return s.strip().toLowerCase(Locale.forLanguageTag("tr-TR"));}
    private GeriBildirimKaydi secili(){return tablo.getSelectionModel().getSelectedItem();}
    private static VBox kart(String ad,Label deger,String renk){
        Label l=new Label(ad);l.setWrapText(true);l.setStyle("-fx-text-fill:#557283;-fx-font-size:13px;");
        deger.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:"+renk+";");
        VBox v=new VBox(5,deger,l);v.setPadding(new Insets(12));v.setMinWidth(0);
        v.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-radius:10;-fx-border-color:#DCE7EE;");return v;
    }
    private static Button buton(String a,boolean ana){
        Button b=new Button(a);b.setStyle(ana?"-fx-background-color:#103653;-fx-text-fill:white;-fx-background-radius:7;-fx-padding:9 12;"
                :"-fx-background-color:white;-fx-text-fill:#103653;-fx-border-color:#B18B45;-fx-border-radius:7;-fx-background-radius:7;-fx-padding:9 12;");return b;
    }
    private Dialog<ButtonType>form(String ad){
        Dialog<ButtonType>d=new Dialog<>();d.initOwner(getScene().getWindow());d.setTitle("DC MEDICA | "+ad);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);d.getDialogPane().setPrefWidth(580);return d;
    }
    private static GridPane izgara(){
        GridPane g=new GridPane();g.setPadding(new Insets(16));g.setHgap(12);g.setVgap(10);
        ColumnConstraints a=new ColumnConstraints();a.setPercentWidth(35);ColumnConstraints b=new ColumnConstraints();
        b.setPercentWidth(65);b.setHgrow(Priority.ALWAYS);g.getColumnConstraints().addAll(a,b);return g;
    }
    private static void satir(GridPane g,int r,String ad,Node n){Label l=new Label(ad);l.setWrapText(true);g.add(l,0,r);g.add(n,1,r);GridPane.setHgrow(n,Priority.ALWAYS);}
    @FunctionalInterface interface Islem{void yap()throws IOException;}
    private void onay(Dialog<ButtonType>d,Islem islem){
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            try{islem.yap();yenile();mesaj.setText("Geri bildirim işlemi kaydedildi.");}
            catch(IOException|IllegalArgumentException ex){e.consume();Alert a=new Alert(Alert.AlertType.ERROR,ex.getMessage(),ButtonType.OK);
                a.initOwner(d.getDialogPane().getScene().getWindow());a.setHeaderText("İşlem yapılamadı");a.showAndWait();}
        });d.showAndWait();
    }
    private Alert uyari(Alert.AlertType tur,String ad,String metin){Alert a=new Alert(tur,metin,ButtonType.OK);a.initOwner(getScene().getWindow());a.setHeaderText(ad);return a;}
    private void hata(Exception e){uyari(Alert.AlertType.ERROR,"İşlem yapılamadı",e.getMessage()).showAndWait();}
    private void csv(){
        FileChooser c=new FileChooser();c.setTitle("Birim memnuniyeti raporunu kaydet");
        c.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV","*.csv"));
        c.setInitialFileName("DC_MEDICA_Memnuniyet_Birim_Raporu.csv");
        var f=c.showSaveDialog(getScene().getWindow());if(f==null)return;
        try{
            // Yalnızca toplu istatistikler dışa aktarılır; hasta numarası, adı ve açıklamalar paylaşılmaz.
            StringBuilder b=new StringBuilder("\uFEFFBirim;Geri bildirim;Puanlı kayıt;Ortalama / 5;Açık şikâyet;Çözülen şikâyet\r\n");
            for(var x:MemnuniyetYonetimi.birimOzetleri(kapsam())){
                String birim=x.birim();if(!birim.isBlank()&&"=+-@".indexOf(birim.stripLeading().charAt(0))>=0)birim="'"+birim;
                b.append('"').append(birim.replace("\"","\"\"")).append('"').append(';').append(x.toplam()).append(';').append(x.puanli()).append(';')
                        .append(x.puanli()==0?"":String.format(Locale.forLanguageTag("tr-TR"),"%.2f",x.ortalama())).append(';')
                        .append(x.acik()).append(';').append(x.cozuldu()).append("\r\n");
            }
            Files.writeString(f.toPath(),b.toString(),StandardCharsets.UTF_8);mesaj.setText("Kişisel bilgiler içermeyen birim özeti kaydedildi.");
        }catch(IOException e){hata(e);}
    }
}

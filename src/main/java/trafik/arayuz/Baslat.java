package trafik.arayuz;

import javafx.application.Application;

/**
 * Programın giriş noktası. Tek jar paketinde ana sınıf Application'dan türemeyen bir sınıf olmalı;
 * bu yüzden main burada, JavaFX'i Uygulama sınıfıyla başlatır.
 */
public class Baslat {
    public static void main(String[] args) {
        Application.launch(Uygulama.class, args);
    }
}

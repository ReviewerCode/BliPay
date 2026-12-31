package com.qlipay.crypto;


import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.File;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

@Component
@Log4j2
public class KeyManager {

    private static final String KEY_DIR = "keys";

    private PublicKey merchantPublicKey;
    private PrivateKey merchantPrivateKey;
    private PublicKey platformPublicKey;
    private PrivateKey platformPrivateKey;
    private PublicKey bankPublicKey;
    private PrivateKey bankPrivateKey;

    @PostConstruct
    public void init() throws Exception {
        File dir = new File(KEY_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        if (!new File(KEY_DIR, "merchant_public.key").exists()) {
            generateAndSave("merchant");
            generateAndSave("platform");
            generateAndSave("bank");
            System.out.println("【KeyManager】首次运行，已生成三方密钥");
        }

        this.merchantPublicKey = loadPublicKey("merchant");
        this.merchantPrivateKey = loadPrivateKey("merchant");
        this.platformPublicKey = loadPublicKey("platform");
        this.platformPrivateKey = loadPrivateKey("platform");
        this.bankPublicKey = loadPublicKey("bank");
        this.bankPrivateKey = loadPrivateKey("bank");

        System.out.println("【KeyManager】密钥加载完成");
    }

    private void generateAndSave(String name) throws Exception {
        KeyPair kp = CryptoUtils.generateRSAKeyPair();
        Files.write(new File(KEY_DIR, name + "_public.key").toPath(),
                CryptoUtils.keyToBase64(kp.getPublic()).getBytes());
        Files.write(new File(KEY_DIR, name + "_private.key").toPath(),
                CryptoUtils.keyToBase64(kp.getPrivate()).getBytes());
    }

    private PublicKey loadPublicKey(String name) throws Exception {
        String content = new String(Files.readAllBytes(new File(KEY_DIR, name + "_public.key").toPath()));
        return CryptoUtils.base64ToPublicKey(content);
    }

    private PrivateKey loadPrivateKey(String name) throws Exception {
        String content = new String(Files.readAllBytes(new File(KEY_DIR, name + "_private.key").toPath()));
        return CryptoUtils.base64ToPrivateKey(content);
    }

    // Getter
    public PublicKey getMerchantPublicKey() { return merchantPublicKey; }
    public PrivateKey getMerchantPrivateKey() { return merchantPrivateKey; }
    public PublicKey getPlatformPublicKey() { return platformPublicKey; }
    public PrivateKey getPlatformPrivateKey() { return platformPrivateKey; }
    public PublicKey getBankPublicKey() { return bankPublicKey; }
    public PrivateKey getBankPrivateKey() { return bankPrivateKey; }
}
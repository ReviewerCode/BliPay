package com.blipay.crypto;



import lombok.extern.log4j.Log4j2;

import java.io.File;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

@Log4j2
public class KeyManager {

    private static final String KEY_DIR = "keys";

    public static void initKeysIfNeeded() throws Exception {
        File dir = new File(KEY_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        if (!new File(KEY_DIR, "merchant_public.key").exists()) {
            generateAndSave("merchant");
            generateAndSave("platform");
            generateAndSave("bank");
            log.info("【密钥管理】首次运行，已生成三方密钥并保存到 keys 目录\n");
        }
    }

    private static void generateAndSave(String name) throws Exception {
        KeyPair kp = CryptoUtils.generateRSAKeyPair();
        Files.write(new File(KEY_DIR, name + "_public.key").toPath(),
                CryptoUtils.keyToBase64(kp.getPublic()).getBytes());
        Files.write(new File(KEY_DIR, name + "_private.key").toPath(),
                CryptoUtils.keyToBase64(kp.getPrivate()).getBytes());
    }

    public static PublicKey loadPublicKey(String name) throws Exception {
        String content = new String(Files.readAllBytes(new File(KEY_DIR, name + "_public.key").toPath()));
        return CryptoUtils.base64ToPublicKey(content);
    }

    public static PrivateKey loadPrivateKey(String name) throws Exception {
        String content = new String(Files.readAllBytes(new File(KEY_DIR, name + "_private.key").toPath()));
        return CryptoUtils.base64ToPrivateKey(content);
    }

    public PrivateKey getPlatformPrivateKey() {
        return null;
    }

    public PublicKey getBankPublicKey() {
        return null;
    }

    public PublicKey getMerchantPublicKey() {
        return null;
    }
}
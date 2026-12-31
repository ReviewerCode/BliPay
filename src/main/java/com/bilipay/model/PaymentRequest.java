package com.bilipay.model;


public class PaymentRequest {
    private String orderNo;
    private String amount;
    private String subject;
    private String encryptedSensitiveData;   // AES加密后的卡号|持卡人
    private String encryptedAesKey;          // RSA加密后的AES密钥
    private String signature;                // 商户签名
    private String merchantPublicKey;

    // Getter & Setter
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getAmount() { return amount; }
    public void setAmount(String amount) { this.amount = amount; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getEncryptedSensitiveData() { return encryptedSensitiveData; }
    public void setEncryptedSensitiveData(String encryptedSensitiveData) { this.encryptedSensitiveData = encryptedSensitiveData; }
    public String getEncryptedAesKey() { return encryptedAesKey; }
    public void setEncryptedAesKey(String encryptedAesKey) { this.encryptedAesKey = encryptedAesKey; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
    public String getMerchantPublicKey() { return merchantPublicKey; }
    public void setMerchantPublicKey(String merchantPublicKey) { this.merchantPublicKey = merchantPublicKey; }
}
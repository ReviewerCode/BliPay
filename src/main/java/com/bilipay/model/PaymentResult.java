package com.bilipay.model;

public class PaymentResult {
    private String orderNo;
    private String amount;
    private String status;
    private String platformTradeNo;
    private String bankTradeNo;
    private String signature;          // 平台签名

    // Getter & Setter
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getAmount() { return amount; }
    public void setAmount(String amount) { this.amount = amount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPlatformTradeNo() { return platformTradeNo; }
    public void setPlatformTradeNo(String platformTradeNo) { this.platformTradeNo = platformTradeNo; }
    public String getBankTradeNo() { return bankTradeNo; }
    public void setBankTradeNo(String bankTradeNo) { this.bankTradeNo = bankTradeNo; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
}
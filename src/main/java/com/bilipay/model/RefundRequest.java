package com.bilipay.model;

public class RefundRequest {
    private String orderNo;
    private String refundAmount;
    private String refundNo;
    private String signature;

    // Getter & Setter
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getRefundAmount() { return refundAmount; }
    public void setRefundAmount(String refundAmount) { this.refundAmount = refundAmount; }
    public String getRefundNo() { return refundNo; }
    public void setRefundNo(String refundNo) { this.refundNo = refundNo; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
}
package com.cbt.paymentservice;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payment")
public class Payment {
    @Id
    @Column(name = "paymentnumber", nullable = false, length = Integer.MAX_VALUE)
    private String paymentnumber;

    @Column(name = "bookingnumber", length = Integer.MAX_VALUE)
    private String bookingnumber;

    @Column(name = "dateofpayment", length = Integer.MAX_VALUE)
    private String dateofpayment;

    @Column(name = "amount", length = Integer.MAX_VALUE)
    private String amount;

    @Column(name = "paymentstatus", length = Integer.MAX_VALUE)
    private String paymentstatus;

    @Column(name = "bookingid", length = Integer.MAX_VALUE)
    private String bookingid;

    public String getPaymentnumber() {
        return paymentnumber;
    }

    public void setPaymentnumber(String paymentnumber) {
        this.paymentnumber = paymentnumber;
    }

    public String getBookingnumber() {
        return bookingnumber;
    }

    public void setBookingnumber(String bookingnumber) {
        this.bookingnumber = bookingnumber;
    }

    public String getDateofpayment() {
        return dateofpayment;
    }

    public void setDateofpayment(String dateofpayment) {
        this.dateofpayment = dateofpayment;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getPaymentstatus() {
        return paymentstatus;
    }

    public void setPaymentstatus(String paymentstatus) {
        this.paymentstatus = paymentstatus;
    }

    public String getBookingid() {
        return bookingid;
    }

    public void setBookingid(String bookingid) {
        this.bookingid = bookingid;
    }

}
package com.ems.employee_management_system.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PayrollAdjustmentRequest {

    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    private Double amount;

    @Size(max = 500)
    private String reason;

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

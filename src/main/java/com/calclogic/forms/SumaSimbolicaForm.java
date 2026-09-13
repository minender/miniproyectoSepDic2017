package com.calclogic.forms;

import org.hibernate.validator.constraints.NotEmpty;

public class SumaSimbolicaForm {

    @NotEmpty(message = "Debe ingresar el primer sumando")
    private String sumando1 = "341";

    @NotEmpty(message = "Debe ingresar el segundo sumando")
    private String sumando2 = "72";

    public SumaSimbolicaForm() {
    }

    public SumaSimbolicaForm(String sumando1, String sumando2) {
        this.sumando1 = sumando1;
        this.sumando2 = sumando2;
    }

    public String getSumando1() {
        return sumando1;
    }

    public void setSumando1(String sumando1) {
        this.sumando1 = sumando1;
    }

    public String getSumando2() {
        return sumando2;
    }

    public void setSumando2(String sumando2) {
        this.sumando2 = sumando2;
    }
}

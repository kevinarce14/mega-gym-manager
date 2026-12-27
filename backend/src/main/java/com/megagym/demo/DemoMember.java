package com.megagym.demo;

import com.megagym.price.PaymentMethod;
import com.megagym.reminder.ReminderType;

import lombok.AccessLevel;
import lombok.Getter;

/**
 * Un socio inventado y la situación que tiene que mostrar.
 *
 * Todo se expresa en días respecto de hoy ("vence en 3 días"), nunca con fechas fijas: así la demo
 * muestra los mismos casos sin importar cuándo se cargue. Se arma encadenando métodos, y lo que no
 * se indica queda en el caso más común.
 */
@Getter(AccessLevel.PACKAGE)
class DemoMember {

    private final String firstName;
    private final String lastName;

    private String photo;
    private boolean withDni = true;
    private String notes;

    private Integer dueInDays;          // vencimiento de la última cuota (negativo: ya venció)
    private Integer paidDaysAgo;        // alternativa: se indica el día del último pago
    private int joinedDaysAgo;          // solo para quien nunca pagó
    private int payments = 1;           // cuántas veces pagó, contando la última
    private int prepaidMonths = 1;      // meses que cubre el último pago
    private PaymentMethod method = PaymentMethod.CASH;

    private int balance;                // lo que quedó debiendo del último pago
    private int firstFeeBalance;        // lo que quedó debiendo de la primera cuota
    private boolean settled;            // pagó ese saldo unos días después
    private boolean paidEarly;          // renovó antes de vencer
    private boolean voidedPayment;      // tiene un pago anulado

    private Integer leftDaysAgo;        // dado de baja
    private int awayMonths;             // estuvo de baja estos meses y volvió
    private ReminderType reminder;
    private int remindedDaysAgo;

    private DemoMember(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /** Su última cuota vence dentro de estos días. */
    static DemoMember dueIn(int days, String firstName, String lastName) {
        DemoMember member = new DemoMember(firstName, lastName);
        member.dueInDays = days;
        return member;
    }

    /** Su última cuota venció hace estos días. */
    static DemoMember overdue(int days, String firstName, String lastName) {
        return dueIn(-days, firstName, lastName);
    }

    static DemoMember paidDaysAgo(int days, String firstName, String lastName) {
        DemoMember member = new DemoMember(firstName, lastName);
        member.paidDaysAgo = days;
        return member;
    }

    /** Se anotó y todavía no pagó ninguna cuota. */
    static DemoMember neverPaid(int joinedDaysAgo, String firstName, String lastName) {
        DemoMember member = new DemoMember(firstName, lastName);
        member.joinedDaysAgo = joinedDaysAgo;
        member.payments = 0;
        return member;
    }

    DemoMember photo(String name) {
        this.photo = name;
        return this;
    }

    DemoMember withoutDni() {
        this.withDni = false;
        return this;
    }

    DemoMember notes(String text) {
        this.notes = text;
        return this;
    }

    DemoMember payments(int count) {
        this.payments = count;
        return this;
    }

    DemoMember prepaid(int months) {
        this.prepaidMonths = months;
        return this;
    }

    DemoMember by(PaymentMethod paymentMethod) {
        this.method = paymentMethod;
        return this;
    }

    DemoMember owes(int amount) {
        this.balance = amount;
        return this;
    }

    DemoMember owesFromFirstFee(int amount) {
        this.firstFeeBalance = amount;
        return this;
    }

    DemoMember settledLater(int amount) {
        this.balance = amount;
        this.settled = true;
        return this;
    }

    DemoMember renewedEarly() {
        this.paidEarly = true;
        return this;
    }

    DemoMember withVoidedPayment() {
        this.voidedPayment = true;
        return this;
    }

    DemoMember left(int daysAgo) {
        this.leftDaysAgo = daysAgo;
        return this;
    }

    DemoMember cameBackAfter(int months) {
        this.awayMonths = months;
        return this;
    }

    DemoMember reminded(ReminderType type, int daysAgo) {
        this.reminder = type;
        this.remindedDaysAgo = daysAgo;
        return this;
    }

    boolean neverPaid() {
        return payments == 0;
    }
}

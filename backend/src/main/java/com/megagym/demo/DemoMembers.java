package com.megagym.demo;

import static com.megagym.demo.DemoMember.dueIn;
import static com.megagym.demo.DemoMember.neverPaid;
import static com.megagym.demo.DemoMember.overdue;
import static com.megagym.demo.DemoMember.paidDaysAgo;
import static com.megagym.price.PaymentMethod.MERCADO_PAGO;
import static com.megagym.price.PaymentMethod.TRANSFER;

import java.util.List;

import com.megagym.reminder.ReminderType;

/**
 * Los 50 socios de la demo. Son personas inventadas y cada grupo cubre casos distintos.
 * Las notas no llevan datos de salud: la app pide no anotarlos.
 * Los estados suponen los umbrales iniciales de Configuración: 3 días "por vencer" y 2 meses "inactivo".
 */
final class DemoMembers {

    private DemoMembers() {
        // Solo datos: no se instancia.
    }

    static final List<DemoMember> ALL = List.of(

            // ---------- Al día (24) ----------
            dueIn(4, "Agustina", "Molina").photo("f01").payments(8), // un día antes de pasar a "por vencer"
            dueIn(27, "Bruno", "Acosta").photo("m01").payments(11).by(TRANSFER),
            dueIn(26, "Camila", "Benítez").photo("f02").payments(6).by(MERCADO_PAGO),
            dueIn(25, "Damián", "Cabrera").photo("m02").payments(12),
            dueIn(24, "Elena", "Domínguez").photo("f07").payments(9)
                    .notes("Viene a la mañana, antes de las 9."),
            dueIn(23, "Facundo", "Escobar").photo("m03").payments(4).by(MERCADO_PAGO),
            dueIn(22, "Gabriela", "Ferreyra").payments(7).by(TRANSFER),
            dueIn(20, "Hernán", "Giménez").photo("m12").payments(10),
            dueIn(19, "Ivana", "Herrera").photo("f04").payments(5).by(MERCADO_PAGO),
            dueIn(17, "Joaquín", "Ibarra").photo("m04").payments(3).withoutDni(),
            dueIn(15, "Karina", "Juárez").photo("f03").payments(8).by(TRANSFER),
            dueIn(13, "Leandro", "Ledesma").payments(2),
            dueIn(11, "Micaela", "Medina").photo("f05").payments(6).by(MERCADO_PAGO),
            dueIn(9, "Nicolás", "Navarro").photo("m05").payments(9),
            dueIn(8, "Olivia", "Ojeda").photo("f06").payments(4).settledLater(25_000) // pagó en dos veces
                    .notes("Pagó la cuota en dos partes."),
            dueIn(6, "Pablo", "Peralta").photo("m06").payments(7).by(TRANSFER).renewedEarly(),
            dueIn(75, "Rocío", "Quiroga").photo("f08").payments(5).prepaid(3).by(TRANSFER)
                    .notes("Pagó tres meses juntos."),
            dueIn(140, "Santiago", "Ramírez").photo("m07").payments(2).prepaid(6).by(MERCADO_PAGO),
            dueIn(18, "Tamara", "Sosa").photo("f09").payments(3).owes(20_000),
            dueIn(14, "Ulises", "Toledo").payments(4).owes(30_000).by(MERCADO_PAGO)
                    .reminded(ReminderType.BALANCE, 0),
            dueIn(21, "Valentina", "Vega").photo("f11").payments(5).owesFromFirstFee(15_000)
                    .notes("Debe un saldo de su primera cuota."),
            dueIn(16, "Walter", "Zárate").photo("m14").payments(6).by(TRANSFER).withVoidedPayment(),
            paidDaysAgo(0, "Ximena", "Aguirre").photo("f12"), // se anotó y pagó hoy
            paidDaysAgo(5, "Yamil", "Bustos").photo("m08").payments(3).by(MERCADO_PAGO).cameBackAfter(4)
                    .notes("Se había dado de baja por un viaje y volvió."),

            // ---------- Por vencer (7) ----------
            dueIn(0, "Zoe", "Cáceres").photo("f13").payments(5),
            dueIn(0, "Adrián", "Duarte").photo("m09").payments(9).by(TRANSFER).reminded(ReminderType.DUE, 0),
            dueIn(1, "Belén", "Espíndola").photo("f15").payments(3).by(MERCADO_PAGO),
            dueIn(1, "Cristian", "Farías").payments(12),
            dueIn(2, "Daniela", "Godoy").photo("f10").payments(6).owes(10_000),
            dueIn(3, "Ezequiel", "Heredia").photo("m10").payments(8).by(TRANSFER),
            dueIn(3, "Florencia", "Iglesias").payments(2).withoutDni().by(MERCADO_PAGO),

            // ---------- Vencidos (11) ----------
            overdue(1, "Gustavo", "Jiménez").photo("m11").payments(7),
            overdue(2, "Helena", "Luna").photo("f14").payments(4).by(TRANSFER),
            overdue(3, "Ignacio", "Maldonado").photo("m13").payments(5), // desde hoy se sugiere el aviso
            overdue(5, "Julieta", "Núñez").payments(10).by(MERCADO_PAGO).reminded(ReminderType.OVERDUE, 1),
            overdue(7, "Lucas", "Ortiz").photo("m15").payments(3).owes(25_000).by(MERCADO_PAGO),
            overdue(10, "Lorena", "Paz").payments(6).by(TRANSFER), // último día en que se sugiere el aviso
            overdue(11, "Mauricio", "Quinteros").payments(8),
            overdue(24, "Natalia", "Roldán").payments(4).owes(30_000),
            overdue(38, "Omar", "Silva").payments(2).withoutDni(),
            overdue(55, "Paula", "Torres").payments(9).by(MERCADO_PAGO),
            neverPaid(2, "Ramiro", "Ugarte").withoutDni().notes("Se anotó y quedó en traer el dinero."),

            // ---------- Inactivos (4) ----------
            overdue(70, "Silvina", "Vera").payments(5).by(TRANSFER),
            overdue(95, "Tomás", "Ybarra").payments(3),
            overdue(130, "Vanesa", "Zalazar").payments(6).owes(20_000),
            neverPaid(90, "Lautaro", "Arias").withoutDni(),

            // ---------- Dados de baja (4): no aparecen en la lista; se reactivan con su DNI ----------
            overdue(4, "Marina", "Bravo").payments(6).left(1).notes("Se mudó."),
            overdue(20, "Federico", "Correa").payments(4).left(12).by(TRANSFER),
            overdue(45, "Carolina", "Díaz").payments(7).left(40),
            overdue(80, "Esteban", "Franco").payments(3).owes(15_000).left(60));
}

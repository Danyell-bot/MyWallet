package com.example.mywallet

import com.example.mywallet.data.*
import com.example.mywallet.ui.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** the money rules: if one of these breaks, the app shows people a wrong number */
class LogicTest {
    private val t = todayDn()
    private fun day(k: Long) = fromDn(t + k)
    /** noon on day t+k, as a time stamp */
    private fun ts(k: Long): Double = ((t + k) * 86_400_000L + 43_200_000L - java.util.TimeZone.getDefault().getOffset((t + k) * 86_400_000L)).toDouble()
    private fun json(s: String) = AppJson.parseToJsonElement(s) as JsonObject
    private val cash = Account(id = "a", name = "Cash", kind = "cash", initial = 1000.0, openDate = day(-60))

    @Test fun balanceCheckSetsTheBalance() {
        val check = Rec(id = "c", ts = ts(-2), type = "check", acct = "a", amount = 500.0, date = day(-2))
        fun bal(vararg r: Rec) = AppState(accounts = listOf(cash), recs = listOf(check) + r).balanceNow(cash)
        assertEquals(500.0, bal(), 0.001)
        // spent before the check on that day: the check already includes it
        assertEquals(500.0, bal(Rec(id = "x", ts = ts(-2) - 1000, type = "expense", acct = "a", amount = 50.0, date = day(-2))), 0.001)
        // spent later the same day
        assertEquals(450.0, bal(Rec(id = "x", ts = ts(-2) + 1000, type = "expense", acct = "a", amount = 50.0, date = day(-2))), 0.001)
        // filled in today for that old day: also already included
        assertEquals(500.0, bal(Rec(id = "x", ts = ts(0), type = "expense", acct = "a", amount = 50.0, date = day(-2))), 0.001)
        assertEquals(470.0, bal(Rec(id = "x", ts = ts(0), type = "expense", acct = "a", amount = 30.0, date = day(-1))), 0.001)
    }

    @Test fun billsDueBeforePaydayAreNotSafeToSpend() {
        val soon = civilFromDays(t + 2)
        val bill = Bill(id = "b", name = "Rent", amount = 300.0, day = soon.third.toInt(), acct = "a", since = day(0))
        val pay = Settings(pay = PayCfg("w", 1, 15, Math.floorMod(t + 4 + 5, 7L).toInt()))   // payday in 5 days
        val s = AppState(accounts = listOf(cash), bills = listOf(bill), settings = pay)
        assertEquals(300.0, s.reservedBefore(t + 5), 0.001)
        assertEquals(140.0, s.safeToday().amount, 0.001)      // (1000 - 300) / 5 days
        assertEquals(200.0, s.copy(bills = emptyList()).safeToday().amount, 0.001)
        // a bill paid from the bank does not touch the cash pool
        val bank = Account(id = "k", name = "Bank", kind = "bank")
        assertEquals(0.0, s.copy(accounts = listOf(cash, bank), bills = listOf(bill.copy(acct = "k"))).reservedBefore(t + 5), 0.001)
        // money you owe counts, money owed to you does not
        val d = Debt(id = "d", who = "Ana", amount = 100.0, due = day(1))
        assertEquals(400.0, s.copy(debts = listOf(d.copy(theyOweMe = false), d.copy(id = "e", theyOweMe = true))).reservedBefore(t + 5), 0.001)
    }

    @Test fun billDueMonths() {
        val at = dn("2026-03-10")
        fun key(b: Bill) = billDue(b, at).key
        assertEquals("2026-03", key(Bill(day = 5)))
        assertEquals("2026-04", key(Bill(day = 5, paid = listOf("2026-03"))))
        assertEquals("missed last month is not forgotten", "2026-02", key(Bill(day = 5, paid = listOf("2026-01"))))
        assertEquals("but it does not go back forever", "2026-02", key(Bill(day = 5, paid = listOf("2025-06"))))
        assertEquals("added after this month's day", "2026-04", key(Bill(day = 5, since = "2026-03-08")))
        assertEquals("added before it", "2026-03", key(Bill(day = 20, since = "2026-03-08")))
        assertEquals("short month", dn("2026-02-28"), billDue(Bill(day = 31, paid = listOf("2026-01")), at).dn)
        assertEquals("2026-03", key(Bill(day = 5, paid = listOf("rubbish"))))
    }

    @Test fun deletingAPaymentReopensWhatItPaid() {
        val r = json("""{"recs":[{"id":"r2","amount":60,"date":"2026-03-04"}],
            "bills":[{"id":"b","paid":["2026-02","2026-03"],"paidBy":{"2026-03":"r1"}}],
            "debts":[{"id":"d","amount":100,"paid":true,"pays":[{"date":"2026-03-01","amount":40,"rec":"r1","recAmt":40},{"date":"2026-03-02","amount":50,"rec":"r2","recAmt":50},{"date":"2026-01-01","amount":10}]}]}""")
        val o = syncLinks(r)
        val bill = o["bills"]!!.jsonArray[0].jsonObject
        assertEquals("the month without a linked record stays paid", listOf("2026-02"), bill["paid"]!!.jsonArray.map { it.jsonPrimitive.content })
        val debt = o["debts"]!!.jsonArray[0].jsonObject
        assertEquals("false", debt["paid"]!!.jsonPrimitive.content)
        assertEquals("edited amount and date follow the record", listOf("60.0" to "2026-03-04", "10" to "2026-01-01"),
            debt["pays"]!!.jsonArray.map { it.jsonObject["amount"]!!.jsonPrimitive.content to it.jsonObject["date"]!!.jsonPrimitive.content })
        // deleting a whole account is different: what was paid stays paid
        val kept = syncLinks(unlink(r, setOf("r1")))
        assertEquals(2, kept["bills"]!!.jsonArray[0].jsonObject["paid"]!!.jsonArray.size)
        assertEquals(3, kept["debts"]!!.jsonArray[0].jsonObject["pays"]!!.jsonArray.size)
    }

    @Test fun backupsNeverCarryThePasscode() {
        val o = withoutLock(json("""{"settings":{"cur":"$","lock":true,"passHash":"x","passSalt":"y","bio":true,"secure":true,"new":1}}"""))
        assertEquals(setOf("cur", "new"), o["settings"]!!.jsonObject.keys)
    }

    @Test fun hiddenAmountsStayHidden() {
        val s = AppState(settings = Settings(hide = true))
        assertFalse(s.money(1234.5).any { it.isDigit() })
        assertTrue(s.unmasked().money(1234.5).contains("1,234"))
    }

    @Test fun bankCycleAndMonths() {
        val at = dn("2026-01-10")
        for (p in listOf("cycle", "custom")) {
            val c = bankPeriod(BankCfg(period = p, startDay = 15), at)
            assertEquals("2025-12-15" to "2026-01-14", fromDn(c.start) to fromDn(c.end))
        }
        assertEquals("2025-12", ymAdd("2026-01", -1)); assertEquals("2027-01", ymAdd("2026-12", 1))
        assertEquals(5000, (1..5000).map { freshId() }.toSet().size)
    }

    @Test fun numbersPeopleType() {
        mapOf("1,250.00" to 1250.0, "1.250,00" to 1250.0, "12,5" to 12.5, "1,250" to 1250.0, "80" to 80.0).forEach { (k, v) ->
            assertEquals(k, v, cleanNumber(k).toDouble(), 0.001); assertEquals(k, v, evalMath(k)!!, 0.001); assertEquals(k, v, parseAmount(k)!!, 0.001)
        }
        assertEquals("1.5", cleanNumber("1.5,")); assertEquals("1.23", cleanNumber("1.2.3")); assertEquals("12", cleanNumber("-12")); assertEquals("-12", cleanNumber("-12", signed = true))
        assertEquals(210.0, evalMath("120+45×2")!!, 0.001)
        assertNull(evalMath("5/0")); assertNull(evalMath("9999999*9999999")); assertNull(evalMath("2+"))
        assertEquals(-50.0, parseAmount("(50.00)")!!, 0.001)
        assertNull(parseDate("2026-02-31", "mdy")); assertEquals("2026-02-03", parseDate("03/02/2026", "dmy"))
    }

    @Test fun oldPhonesMakeTheSameKey() {
        val salt = ByteArray(16) { it.toByte() }
        for (p in listOf("1234", "Secret1", "ma\u00F1ana \u20B1")) assertTrue(p, slowKey(p, salt, 1000, byHand = true).contentEquals(slowKey(p, salt, 1000, byHand = false)))
    }

    @Test fun receiptTotals() {
        // labels in one column, prices in another, a little crooked: the way the text reader returns them
        val left = listOf("SUNRISE MINIMART", "Rice 5kg", "SUBTOTAL", "VAT", "TOTAL", "CASH", "CHANGE").mapIndexed { i, s -> Piece(s, 60, i * 80, i * 80 + 44) }
        val right = listOf("475.50", "475.50", "57.06", "532.56", "600.00", "67.44").mapIndexed { i, s -> Piece(s, 700, i * 80 + 90, i * 80 + 134) }
        val r = parseReceipt(rowsOf(left + right))
        assertEquals(532.56, r.total!!, 0.001); assertEquals("SUNRISE MINIMART", r.merchant)
        assertEquals(532.56, parseReceipt("TOTAL 532.56\nAMOUNT PAID 600.00\nCHANGE 67.44").total!!, 0.001)
        assertEquals(68.0, parseReceipt("Amount 68.00\nRef No. 7947 418 384037").total!!, 0.001)
        assertEquals(1250.0, parseReceipt("Grand Total\nPHP 1,250.00").total!!, 0.001)
    }

    @Test fun everyPaletteIsReadable() {
        for (st in UI_STYLES) for (p in PALETTES) {
            MwStyle.apply(st.id); MwTheme.apply(p.id, "")
            val who = st.id + " + " + p.id
            val solid = MW.Bg
            assertTrue("$who accent", contrast(MW.Accent, solid) >= 3f)
            assertTrue("$who mint", contrast(MW.Mint, solid) >= 4.5f)
            assertTrue("$who button text", contrast(MW.OnAccent, MW.Accent) >= 4f)
            for ((n, c) in listOf("ink" to MW.Ink, "rose" to MW.Rose, "amber" to MW.Amber)) assertTrue("$who $n", contrast(c, solid) >= 4.5f)
        }
        MwStyle.apply("classic"); MwTheme.apply("default", "")
    }
}

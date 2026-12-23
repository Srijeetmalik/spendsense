package com.spendsense.app.sms

import com.spendsense.app.data.Category
import com.spendsense.app.data.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    private val ts = 1_700_000_000_000L

    private fun parse(body: String, sender: String? = "HDFCBK") = SmsParser.parse(body, sender, ts)

    @Test
    fun `parses HDFC UPI debit with VPA merchant name`() {
        val tx = parse(
            "Rs.500.00 debited from a/c **1234 on 01-01-24 to VPA swiggy@axisbank (Swiggy). UPI Ref 123456789. Available Bal: Rs.10000.00. Not you? Call 18002586161.",
            "VM-HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(500.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals("Swiggy", tx.merchant)
        assertEquals(Category.FOOD, tx.category)
        assertEquals("HDFC Bank", tx.bank)
        assertEquals("1234", tx.account)
        assertTrue(tx.sourceKey.startsWith("sms:VM-HDFCBK:"))
    }

    @Test
    fun `picks transaction amount and ignores available balance`() {
        val tx = parse(
            "Your A/c X1234 debited with INR 300.00 on 01/01/2024. Info: UPI/merchant@paytm. Avl Bal: INR 5,000.00",
            "SBIINB"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(300.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals("State Bank of India", tx.bank)
        assertEquals("1234", tx.account)
        assertEquals(Category.TRANSFERS, tx.category)
        assertEquals("UPI Payment", tx.merchant)
    }

    @Test
    fun `parses SBI transfer to BigBasket`() {
        val tx = parse(
            "Dear Customer, Your A/c XX1234 has been debited by Rs 250.00 on 01Jan24. Transfer to BIGBASKET. Ref No 123456. Available Balance Rs 5000.00",
            "SBIINB"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(250.0, tx!!.amount, 0.001)
        assertEquals("BigBasket", tx.merchant)
        assertEquals(Category.GROCERIES, tx.category)
        assertEquals("State Bank of India", tx.bank)
        assertEquals("1234", tx.account)
    }

    @Test
    fun `parses salary credit`() {
        val tx = parse(
            "ICICI Bank Account XX1234 credited with INR 85,000.00 on 01-Jan-24 by SALARY. Available Balance: INR 1,25,000.00.",
            "ICICIB"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(85_000.0, tx!!.amount, 0.001)
        assertEquals(TxType.CREDIT, tx.type)
        assertEquals("Salary", tx.merchant)
        assertEquals(Category.INCOME, tx.category)
        assertEquals("ICICI Bank", tx.bank)
        assertEquals("1234", tx.account)
    }

    @Test
    fun `parses credit card spend that mentions available credit limit`() {
        val tx = parse(
            "INR 1,999.00 spent on your Axis Bank Credit Card ending 4321 at Amazon on 05-01-2024. Available credit limit: INR 50,000.00",
            "AXISBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(1_999.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals("Amazon", tx.merchant)
        assertEquals(Category.SHOPPING, tx.category)
        assertEquals("Axis Bank", tx.bank)
        assertEquals("4321", tx.account)
    }

    @Test
    fun `parses Kotak sent UPI payment and humanises VPA handle`() {
        val tx = parse(
            "Sent Rs. 250 from your Kotak Bank Account XX1234 to rahul.sharma@okaxis on 01-01-24. Ref 123456. Not you? Call 18002586161.",
            "KOTAKB"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(250.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals("Rahul Sharma", tx.merchant)
        assertEquals(Category.TRANSFERS, tx.category)
        assertEquals("Kotak Mahindra Bank", tx.bank)
        assertEquals("1234", tx.account)
    }

    @Test
    fun `parses ATM withdrawal and ignores city after at`() {
        val tx = parse(
            "Rs 2,000 withdrawn from ATM using HDFC Bank Debit Card XX1234 at Mumbai on 01-01-24. Avl Bal Rs 8,000.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(2_000.0, tx!!.amount, 0.001)
        assertEquals("ATM Withdrawal", tx.merchant)
        assertEquals(Category.CASH, tx.category)
        assertEquals("1234", tx.account)
    }

    @Test
    fun `parses Netflix debit from towards clause`() {
        val tx = parse(
            "Rs 649.00 debited from A/c XX1234 towards NETFLIX on 05-01-2024. Avl Bal Rs 5000.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(649.0, tx!!.amount, 0.001)
        assertEquals("Netflix", tx.merchant)
        assertEquals(Category.ENTERTAINMENT, tx.category)
    }

    @Test
    fun `parses Zerodha SIP as investment`() {
        val tx = parse(
            "Rs 5,000.00 debited from A/c XX1234 towards ZERODHA SIP on 05-01-2024. Ref 12345.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(5_000.0, tx!!.amount, 0.001)
        assertEquals("Zerodha", tx.merchant)
        assertEquals(Category.INVESTMENTS, tx.category)
    }

    @Test
    fun `parses IRCTC as travel`() {
        val tx = parse(
            "INR 1,250.00 debited from A/c XX1234 on 01-01-2024 to IRCTC. Ref 123456.",
            "SBINB"
        )
        assertNotNull(tx)
        tx!!
        assertEquals("IRCTC", tx.merchant)
        assertEquals(Category.TRAVEL, tx.category)
    }

    @Test
    fun `parses electricity bill as utilities`() {
        val tx = parse(
            "Rs 1,400.00 debited from A/c XX1234 towards BESCOM ELECTRICITY BILL on 05-01-2024.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals("BESCOM", tx.merchant)
        assertEquals(Category.BILLS, tx.category)
    }

    @Test
    fun `extracts merchant from structured Info field`() {
        val tx = parse(
            "Rs 450.00 debited from A/c XX1234 on 01-01-24. Info: UPI/P2M/123456789/SWIGGY. Avl Bal Rs 1000.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals("Swiggy", tx.merchant)
        assertEquals(Category.FOOD, tx.category)
    }

    @Test
    fun `parses credit card used for at merchant`() {
        val tx = parse(
            "Your HDFC Bank Credit Card ending 4321 has been used for Rs 2,000 at Amazon on 01-01-2024.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(2_000.0, tx!!.amount, 0.001)
        assertEquals("Amazon", tx.merchant)
        assertEquals(Category.SHOPPING, tx.category)
        assertEquals("4321", tx.account)
    }

    @Test
    fun `prefers debit amount when cashback is mentioned later`() {
        val tx = parse(
            "Rs 500.00 debited from A/c XX1234 to VPA zomato@paytm (Zomato). Cashback of Rs 25 credited to your account.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(500.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals("Zomato", tx.merchant)
        assertEquals(Category.FOOD, tx.category)
    }

    @Test
    fun `parses money received from a VPA as credit`() {
        val tx = parse(
            "Rs 1,500.00 received from priya.nair@okhdfcbank on 01-01-24. UPI Ref 123456.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(1_500.0, tx!!.amount, 0.001)
        assertEquals(TxType.CREDIT, tx.type)
        assertEquals("Priya Nair", tx.merchant)
        assertEquals(Category.INCOME, tx.category)
    }

    @Test
    fun `parses refund as credit`() {
        val tx = parse(
            "Refund of Rs 1,200.00 credited to A/c XX1234 for order. Avl Bal Rs 10,000.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(1_200.0, tx!!.amount, 0.001)
        assertEquals(TxType.CREDIT, tx.type)
        assertEquals("Refund", tx.merchant)
        assertEquals(Category.INCOME, tx.category)
    }

    @Test
    fun `parses credit card bill payment as transfer`() {
        val tx = parse(
            "Payment of Rs 5,000 made to HDFC Bank Credit Card XX4321. Thank you.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(5_000.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
        assertEquals(Category.TRANSFERS, tx.category)
        assertEquals("Credit Card Spend", tx.merchant)
    }

    @Test
    fun `supports amount without currency marker next to verb`() {
        val tx = parse(
            "Your A/c XX1234 debited by 500 on 01-01-24. Avl Bal 10000.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(500.0, tx!!.amount, 0.001)
        assertEquals(TxType.DEBIT, tx.type)
    }

    @Test
    fun `parses payment received from person as credit not debit`() {
        val tx = parse(
            "Payment of Rs 750 received from Rahul via UPI on 01-01-24.",
            "HDFCBK"
        )
        assertNotNull(tx)
        tx!!
        assertEquals(750.0, tx!!.amount, 0.001)
        assertEquals(TxType.CREDIT, tx.type)
        assertEquals("Rahul", tx.merchant)
    }

    @Test
    fun `rejects OTP messages`() {
        assertNull(
            parse("123456 is your OTP for transaction of Rs 500.00 at Amazon. Do not share with anyone.", "HDFCBK")
        )
    }

    @Test
    fun `rejects failed payments`() {
        assertNull(parse("Your UPI payment of Rs 500 to Zomato failed. Amount will be refunded.", "HDFCBK"))
    }

    @Test
    fun `rejects future debits`() {
        assertNull(parse("Rs 500 will be debited from your account on 10-01-2024 for Netflix subscription.", "HDFCBK"))
    }

    @Test
    fun `rejects credit card dues`() {
        assertNull(
            parse(
                "Your HDFC Bank Credit Card bill of Rs 12,000 is due on 15-01-2024. Minimum amount due Rs 600.",
                "HDFCBK"
            )
        )
    }

    @Test
    fun `rejects balance-only messages`() {
        assertNull(parse("Your A/c XX1234 has Available Balance Rs 10,000.00 as on 01-01-2024.", "HDFCBK"))
    }

    @Test
    fun `rejects cashback marketing`() {
        assertNull(parse("Get Rs 500 cashback on your next Amazon purchase! Offer valid till 31 Jan.", "HDFCBK"))
    }

    @Test
    fun `rejects personal messages from phone numbers`() {
        assertNull(parse("Hey, I paid Rs 500 for dinner yesterday. Will transfer my share soon.", "+919876543210"))
        assertNull(parse("Paid Rs 500 to Rahul for tickets", "9876543210"))
    }

    @Test
    fun `rejects collect requests`() {
        assertNull(parse("Rahul has sent you a payment request of Rs 500. Approve to pay.", "HDFCBK"))
    }

    @Test
    fun `detects bank from sender prefix`() {
        val tx = parse("Rs 100 debited from A/c XX1234 towards SWIGGY on 01-01-24.", "VM-ICICIB")
        assertNotNull(tx)
        tx!!
        assertEquals("ICICI Bank", tx.bank)
    }
}

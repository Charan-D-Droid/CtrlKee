// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OtpExtractorTest {
    private fun ok(expected: String, text: String) = assertEquals(expected, OtpExtractor.extract(text), text)
    private fun none(text: String) = assertNull(OtpExtractor.extract(text), text)

    @Test fun codeFirst() = ok("123456", "123456 is your verification code")
    @Test fun otpIs() = ok("4821", "Your OTP is 4821")
    @Test fun useToLogIn() = ok("482913", "Use 482913 to log in")
    @Test fun googlePrefix() = ok("123456", "G-123456 is your Google verification code")
    @Test fun facebookFiveDigits() = ok("12345", "FB-12345 is your Facebook confirmation code")
    @Test fun otpDashPrefix() = ok("123456", "OTP-123456 is your login code")
    @Test fun spacedGroups() = ok("123456", "code: 12 34 56")
    @Test fun dashedGroups() = ok("123456", "Your code is 123-456")
    @Test fun lowercase() = ok("654321", "your otp is 654321")
    @Test fun emailSubject() = ok("482913", "Your verification code is 482913")
    @Test fun emailWithExpiry() = ok("7391", "Confirm your email with code 7391 (expires in 10 minutes)")
    @Test fun alphanumericAfterKeyword() = ok("A1B2C3", "Your code: A1B2C3")
    @Test fun eightDigits() = ok("98765432", "Your PIN is 98765432")
    @Test fun yearDirectlyAfterKeyword() = ok("2047", "Your OTP is 2047")
    @Test fun yearElsewhereIgnored() = ok("482913", "Happy new year 2026! Your verification code is 482913")
    @Test fun amountNotReturned() = ok("998877", "OTP 998877 for txn of Rs.500 at Amazon")
    @Test fun amountWithSpaceNotReturned() =
        ok("837261", "Dear customer, your OTP for UPI transaction of Rs 5000 is 837261. Valid for 10 min.")
    @Test fun indianBankSms() = ok(
        "123456",
        "123456 is your OTP for txn of INR 2,500.00 at Flipkart. Do not share this OTP with anyone. Valid for 10 minutes."
    )
    @Test fun validityInSecondsIgnored() = ok("482913", "Your code is 482913, valid for 3600 seconds")
    @Test fun referenceNumberIgnored() = ok("1234", "Use 1234 as OTP, do not share. Ref no 987654")
    @Test fun orderNumberIgnored() = ok("482913", "Your OTP is 482913. Do not share it. Order 55123 shipped")

    @Test fun noKeyword() = none("Your Swiggy order #48291 is on the way")
    @Test fun hashNumberWithKeyword() = none("Your order #48291 is confirmed")
    @Test fun bareYearWithKeyword() = none("Meeting at 10:30 on 2026 confirmed")
    @Test fun dateOnly() = none("Your verification code expires on 12-05-2026. Reply STOP")
    @Test fun phoneNumber() = none("Call 555-123-4567 to verify your account")
    @Test fun internationalPhone() = none("Call +91 98765 43210 to confirm")
    @Test fun nineDigits() = none("Your OTP 123456789")
    @Test fun keywordWithoutCode() = none("Your OTP will arrive shortly")
    @Test fun alphanumericWithoutKeyword() = none("Order A1B2C3 shipped")
    @Test fun promoCode() = none("Use code SAVE20 for 20% off")
    @Test fun empty() = none("")
}

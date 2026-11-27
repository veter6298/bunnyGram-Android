/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package app.bunnygram.messenger.inline

import app.bunnygram.messenger.AngleUnit
import app.bunnygram.messenger.MeasureSystem
import app.bunnygram.messenger.inline.math.MathOptions
import app.bunnygram.messenger.inline.time.TimeZoneOptions
import app.bunnygram.messenger.inlineAngleUnit
import app.bunnygram.messenger.inlineCurrencyRates
import app.bunnygram.messenger.inlineDigitGrouping
import app.bunnygram.messenger.inlineMathResult
import app.bunnygram.messenger.inlineMeasureSystem
import app.bunnygram.messenger.inlineResults
import app.bunnygram.messenger.inlineTimeZones
import app.bunnygram.messenger.inlineUnitConversion

import org.telegram.messenger.LocaleController

import java.time.ZoneId

object InlineResults {

    private val imperialRegions = setOf("US", "LR", "MM")

    fun isImperial(): Boolean = when (inlineMeasureSystem) {
        MeasureSystem.AUTO -> LocaleController.getInstance().systemDefaultLocale?.country in imperialRegions
        MeasureSystem.METRIC -> false
        MeasureSystem.IMPERIAL -> true
    }

    fun isEnabled(): Boolean =
        inlineResults && (inlineMathResult || inlineCurrencyRates || inlineUnitConversion || inlineTimeZones)

    fun options(rates: InlineRates, decimalSeparator: Char, allFeatures: Boolean = false): MathOptions {
        val currencies = allFeatures || inlineCurrencyRates
        return MathOptions(
            decimalSeparator,
            if (currencies) rates else null,
            if (currencies) rates.localCurrency() else null,
            allFeatures || inlineMathResult,
            allFeatures || inlineUnitConversion,
            inlineAngleUnit == AngleUnit.DEGREES,
            inlineDigitGrouping,
            if (allFeatures || inlineTimeZones) TimeZoneOptions(ZoneId.systemDefault(), places = InlineZonePlaces::lookup) else null,
            isImperial()
        )
    }
}

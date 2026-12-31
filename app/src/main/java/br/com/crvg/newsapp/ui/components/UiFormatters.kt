package br.com.crvg.newsapp.ui.components

import br.com.crvg.newsapp.domain.filter.QuietHoursPolicy
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ThemePreset
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

object UiFormatters {
    private val locale = Locale.forLanguageTag("pt-BR")
    private val postDateTime = DateTimeFormatter.ofPattern("dd/MM · HH:mm", locale).withZone(QuietHoursPolicy.CLUB_ZONE)
    private val date = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale).withZone(QuietHoursPolicy.CLUB_ZONE)
    private val time = DateTimeFormatter.ofPattern("HH:mm", locale).withZone(QuietHoursPolicy.CLUB_ZONE)
    private val matchDay = DateTimeFormatter.ofPattern("EEE, d MMM", locale).withZone(QuietHoursPolicy.CLUB_ZONE)

    fun postDateTime(epoch: Long): String = postDateTime.format(Instant.ofEpochMilli(epoch))
    fun matchDay(epoch: Long): String = matchDay.format(Instant.ofEpochMilli(epoch)).replace(".", "")
    fun date(epoch: Long): String = date.format(Instant.ofEpochMilli(epoch))
    fun time(epoch: Long): String = time.format(Instant.ofEpochMilli(epoch))
    fun minute(value: Int): String = String.format(locale, "%02d:%02d", value / 60, value % 60)

    fun relative(epoch: Long, now: Long): String {
        val minutes = (now - epoch) / 60_000
        return when {
            epoch > now -> date(epoch)
            minutes < 1 -> "Agora"
            minutes < 60 -> "Há " + minutes + " min"
            minutes < 1440 -> "Há " + (minutes / 60) + " h"
            else -> date(epoch)
        }
    }
}

fun NewsCategory.label(): String = when (this) {
    NewsCategory.PROFISSIONAL -> "Profissional"
    NewsCategory.BASE -> "Base"
    NewsCategory.FEMININO -> "Feminino"
    NewsCategory.FUTSAL -> "Futsal"
    NewsCategory.AREIA -> "Areia"
    NewsCategory.OUTRAS -> "Outras"
}

fun ThemePreset.label(): String = when (this) {
    ThemePreset.DARK_HOME -> "Camisas Negras"
    ThemePreset.LIGHT_AWAY -> "Camisas Brancas"
    ThemePreset.THIRD_KIT -> "3º Kit Amarelinho"
}

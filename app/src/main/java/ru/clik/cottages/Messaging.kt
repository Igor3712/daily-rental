package ru.clik.cottages

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Открытие ссылок и отправка заявки оператору в мессенджер. */
object Messaging {

    fun openUrl(ctx: Context, url: String) {
        if (url.isBlank()) return
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, "Не удалось открыть ссылку", Toast.LENGTH_LONG).show()
        }
    }

    /** Открывает чат оператора в выбранном мессенджере с готовым текстом заявки */
    fun send(ctx: Context, m: Messenger, text: String) {
        if (m.copyText) {
            copyToClipboard(ctx, text)
            Toast.makeText(
                ctx,
                "Текст заявки скопирован. Если он не появился в чате сам — вставьте его.",
                Toast.LENGTH_LONG
            ).show()
        }
        val link = m.linkTemplate.replace("{text}", Uri.encode(text))
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(
                ctx,
                "Не удалось открыть ${m.title}. Установите приложение или выберите другой способ.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /** Запасной способ: системное окно «Поделиться» (подойдёт любой установленный мессенджер) */
    fun share(ctx: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(Intent.createChooser(intent, "Отправить через…"))
    }

    private fun copyToClipboard(ctx: Context, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Заявка", text))
    }
}

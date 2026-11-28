package pt.ricardo.vigia

import android.content.Context
import java.time.LocalDate

/**
 * Kit para 72 horas em casa, na linha do que a Protecção Civil e a Comissão Europeia
 * recomendam às famílias. Serve para qualquer crise (cheias, apagão, sismo), não só para esta.
 */
data class ItemKit(val id: String, val texto: String, val nota: String? = null)
data class GrupoKit(val nome: String, val itens: List<ItemKit>)

val KIT = listOf(
    GrupoKit(
        "Água e comida",
        listOf(
            ItemKit("agua", "Água engarrafada para 3 dias", "Conta 2 a 3 litros por pessoa e por dia. Para 7 pessoas, entre 42 e 63 litros."),
            ItemKit("comida", "Comida que não precisa de frio nem de lume", "Enlatados, tostas, bolachas, frutos secos, leite UHT."),
            ItemKit("comida_segura", "Reserva dos alimentos que os miúdos aceitam comer", "Para 3 dias, porque numa crise não é altura de experimentar."),
            ItemKit("abre_latas", "Abre-latas manual"),
        ),
    ),
    GrupoKit(
        "Saúde",
        listOf(
            ItemKit("medicacao", "Medicação habitual para pelo menos uma semana", "E cópia das receitas."),
            ItemKit("socorros", "Kit de primeiros socorros"),
            ItemKit("higiene", "Higiene básica", "Toalhitas, gel desinfectante, sacos do lixo, papel higiénico."),
        ),
    ),
    GrupoKit(
        "Luz, energia e notícias",
        listOf(
            ItemKit("radio", "Rádio a pilhas ou de manivela", "Sem rede nem electricidade, é por aqui que chegam os avisos oficiais."),
            ItemKit("lanterna", "Lanternas e pilhas de reserva"),
            ItemKit("powerbank", "Powerbanks carregados"),
            ItemKit("fosforos", "Fósforos ou isqueiro e velas"),
        ),
    ),
    GrupoKit(
        "Dinheiro e documentos",
        listOf(
            ItemKit("dinheiro", "Dinheiro em notas e moedas", "Multibanco e pagamentos por telemóvel podem falhar."),
            ItemKit("documentos", "Cópias dos documentos da família", "Em papel, num saco estanque, e numa pen."),
            ItemKit("contactos_papel", "Contactos importantes escritos em papel"),
        ),
    ),
    GrupoKit(
        "Família e casa",
        listOf(
            ItemKit("ponto_encontro", "Ponto de encontro combinado com todos", "Escreve-o mais abaixo, em Plano da família."),
            ItemKit("conforto", "Coisas que acalmam os miúdos", "Auscultadores, objecto de conforto, tablet carregado com o que já conhecem."),
            ItemKit("roupa", "Roupa quente e mantas para todos"),
            ItemKit("cortes", "Saber fechar a água, o gás e a electricidade"),
            ItemKit("deposito", "Depósito do carro sempre acima de metade"),
            ItemKit("apito", "Apito", "Para dar sinal se ficares preso."),
        ),
    ),
)

val TOTAL_KIT = KIT.sumOf { it.itens.size }

data class Contacto(val nome: String, val numero: String?, val url: String?, val nota: String) {
    val numeroVisivel get() = when (numero) {
        "808242424" -> "808 24 24 24"
        "800250250" -> "800 250 250"
        else -> numero
    }
}

val CONTACTOS = listOf(
    Contacto("Emergência", "112", null, "Bombeiros, INEM e polícia"),
    Contacto("SNS 24", "808242424", null, "Aconselhamento de saúde, 24 horas"),
    Contacto("Centro de Informação Antivenenos", "800250250", null, "Intoxicações, 24 horas"),
    Contacto("Protecção Civil", null, "https://prociv.gov.pt", "Avisos e conselhos à população"),
    Contacto("IPMA", null, URL_IPMA, "Avisos meteorológicos e sismos"),
)

object KitPrefs {
    private const val PREFS = "kit"
    private const val K_MARCADOS = "marcados"
    private const val K_REVISTO = "revisto"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun marcados(ctx: Context): Set<String> = sp(ctx).getStringSet(K_MARCADOS, emptySet())!!.toSet()

    fun alternar(ctx: Context, id: String, valor: Boolean): Set<String> {
        val novo = marcados(ctx).toMutableSet().apply { if (valor) add(id) else remove(id) }
        sp(ctx).edit().putStringSet(K_MARCADOS, novo).apply()
        return novo
    }

    fun prontos(ctx: Context): Int {
        val ids = KIT.flatMap { g -> g.itens.map { it.id } }.toSet()
        return marcados(ctx).count { it in ids }
    }

    fun revisto(ctx: Context): LocalDate? =
        sp(ctx).getString(K_REVISTO, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun marcarRevisto(ctx: Context): LocalDate {
        val hoje = LocalDate.now()
        sp(ctx).edit().putString(K_REVISTO, hoje.toString()).apply()
        return hoje
    }

    fun texto(ctx: Context, chave: String): String = sp(ctx).getString("txt_$chave", "") ?: ""
    fun guardarTexto(ctx: Context, chave: String, valor: String) {
        sp(ctx).edit().putString("txt_$chave", valor).apply()
    }
}

package bg.anastasov.aptechka.data

import java.time.LocalDate
import java.time.YearMonth

/** Примерни данни, за да се види как изглежда приложението. */
object Demo {
    fun db(settings: Settings): Db {
        val now = YearMonth.now()
        fun ym(plus: Long): Pair<Int, Int> = now.plusMonths(plus).let { it.year to it.monthValue }
        val ivo = Member(1, "Иво", "аз", "", "0+", "", "", "", "", "", "", 0)
        val kid = Member(2, "Дете", "син", "7 г.", "A+", "", "", "д-р [ИМЕ]", "", "Иво", "", 3)
        val mom = Member(3, "Мама", "майка", "74 г.", "A+", "Пеницилин, Аналгин", "Високо кръвно, висок холестерол", "д-р [ИМЕ]", "", "Иво (син)", "", 1)
        var id = 100L
        fun med(name: String, form: Form, qty: Int, exp: Pair<Int, Int>, cat: String, owner: Long = 0, plan: Plan? = null, opened: Long = 0, note: String = "") =
            Med(id++, name, form, qty, exp.first, exp.second, owner, cat, note, opened, plan = plan)
        val meds = listOf(
            med("Пантенол спрей", Form.SPRAY, -1, ym(-1), "Кожа и рани"),
            med("Нурофен за деца, сироп", Form.SYR, 1, ym(1), "Деца", 2, opened = LocalDate.now().minusDays(41).toEpochDay()),
            med("Лоратадин 10 мг", Form.TAB, 4, ym(1), "Алергия"),
            med("Смекта", Form.SACH, 6, ym(2), "Стомах"),
            med("Парацетамол 500 мг", Form.TAB, 18, ym(21), "Болка и температура"),
            med("Ибупрофен 400 мг", Form.TAB, 9, ym(14), "Болка и температура"),
            med("Бисопролол 5 мг", Form.TAB, 24, ym(16), "Сърце и кръвно", 3, Plan(listOf(8 * 60), 127, 1)),
            med("Аторвастатин 20 мг", Form.TAB, 3, ym(11), "Сърце и кръвно", 3, Plan(listOf(20 * 60), 127, 1)),
            med("Витамин D3", Form.DROP, 1, ym(9), "Витамини", 2, Plan(listOf(8 * 60 + 30), 127, 1)),
            med("Бепантен мехлем", Form.CREAM, 1, ym(18), "Кожа и рани"),
            med("Отривин капки за нос", Form.DROP, 1, ym(5), "Простуда"),
        )
        var db = Db(meds, listOf(ivo, kid, mom), emptyList(), settings.copy(notified = emptyMap()))
        // сутрешното на мама е изпито
        val today = LocalDate.now()
        Slots.day(db, today).filter { it.med.name.startsWith("Бисопролол") }.forEach { db = Logic.take(db, it.med.id, it.slot) }
        return db
    }
}

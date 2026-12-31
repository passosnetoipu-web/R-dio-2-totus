package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ScheduleDaysHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ExternalSourceEntity::class,
        VoiceClipEntity::class,
        DjScriptEntity::class,
        ScheduleItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RadioDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun externalSourceDao(): ExternalSourceDao
    abstract fun voiceClipDao(): VoiceClipDao
    abstract fun djScriptDao(): DjScriptDao
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: RadioDatabase? = null

        fun getInstance(context: Context): RadioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RadioDatabase::class.java,
                    "totus_tuus_radio.db"
                )
                    .addCallback(SeedCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class SeedCallback(private val appContext: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val database = getInstance(appContext)
                    seedDefaults(database)
                }
            }
        }

        private suspend fun seedDefaults(db: RadioDatabase) {
            // Default playlists ready for immediate track assignment
            db.playlistDao().insert(
                PlaylistEntity(
                    name = "Treino Pesado",
                    description = "Energia máxima para musculação e alta intensidade"
                )
            )
            db.playlistDao().insert(
                PlaylistEntity(
                    name = "Cardio & Ritmo",
                    description = "Faixas animadas para esteira, bike e funcional"
                )
            )
            db.playlistDao().insert(
                PlaylistEntity(
                    name = "Alongamento & Foco",
                    description = "Clima leve para abertura, pausa e pós-treino"
                )
            )

            // Default PT-BR DJ scripts including the user's exact example phrases
            db.djScriptDao().insertAll(
                listOf(
                    DjScriptEntity(
                        title = "Saudação da Manhã",
                        text = "Bom dia! Você está na Rádio Academia Totus Tuus!",
                        djGender = "BOTH",
                        category = "VINHETA"
                    ),
                    DjScriptEntity(
                        title = "Foco na Saúde",
                        text = "Vamos treinar! Sua saúde merece o melhor!",
                        djGender = "MALE",
                        category = "MOTIVACIONAL"
                    ),
                    DjScriptEntity(
                        title = "Superação Diária",
                        text = "Não desista! Cada treino é uma conquista!",
                        djGender = "FEMALE",
                        category = "MOTIVACIONAL"
                    ),
                    DjScriptEntity(
                        title = "Slogan Oficial",
                        text = "Rádio Academia Totus Tuus: energia que transforma!",
                        djGender = "BOTH",
                        category = "VINHETA"
                    ),
                    DjScriptEntity(
                        title = "Lembrete de Hidratação",
                        text = "Atenção atletas! Beba água regularmente durante o treino para manter a energia e o desempenho lá em cima.",
                        djGender = "FEMALE",
                        category = "COMUNICADO"
                    ),
                    DjScriptEntity(
                        title = "Organização da Sala",
                        text = "Pessoal, após finalizar sua série, lembre-se de guardar os halteres e anilhas no lugar. A academia agradece!",
                        djGender = "MALE",
                        category = "COMUNICADO"
                    )
                )
            )

            // Default daily schedule template (user can edit/toggle anytime)
            db.scheduleDao().insertAll(
                listOf(
                    ScheduleItemEntity(
                        title = "Abertura da Academia",
                        hour = 6,
                        minute = 0,
                        daysMask = ScheduleDaysHelper.ALL_DAYS,
                        actionType = "DJ_ANNOUNCEMENT",
                        customMessage = "Bom dia! Você está na Rádio Academia Totus Tuus! Vamos começar o dia com muita energia!"
                    ),
                    ScheduleItemEntity(
                        title = "Motivacional da Manhã",
                        hour = 8,
                        minute = 30,
                        daysMask = ScheduleDaysHelper.WEEKDAYS,
                        actionType = "MOTIVATIONAL",
                        customMessage = "Vamos treinar! Sua saúde merece o melhor!"
                    ),
                    ScheduleItemEntity(
                        title = "Chamada do Meio-Dia",
                        hour = 12,
                        minute = 0,
                        daysMask = ScheduleDaysHelper.ALL_DAYS,
                        actionType = "DJ_ANNOUNCEMENT",
                        customMessage = "Rádio Academia Totus Tuus: energia que transforma! Hora de manter o foco e cuidar da sua saúde."
                    ),
                    ScheduleItemEntity(
                        title = "Força da Tarde",
                        hour = 17,
                        minute = 30,
                        daysMask = ScheduleDaysHelper.WEEKDAYS,
                        actionType = "MOTIVATIONAL",
                        customMessage = "Não desista! Cada treino é uma conquista!"
                    ),
                    ScheduleItemEntity(
                        title = "Lembrete de Encerramento",
                        hour = 21,
                        minute = 45,
                        daysMask = ScheduleDaysHelper.WEEKDAYS,
                        actionType = "COMMERCIAL",
                        customMessage = "Obrigado por treinar na Academia Totus Tuus hoje! Descanse bem e esperamos você amanhã."
                    )
                )
            )
        }
    }
}

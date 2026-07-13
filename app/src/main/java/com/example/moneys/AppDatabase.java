package com.example.moneys;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import androidx.annotation.NonNull;
import androidx.sqlite.db.SupportSQLiteDatabase;
import java.util.concurrent.Executors;

@Database(entities = {Transaction.class, Wallet.class, Category.class, Tag.class, SavingsAction.class}, version = 26)
public abstract class AppDatabase extends RoomDatabase {
    private static AppDatabase instance;

    public abstract TransactionDao transactionDao();
    public abstract WalletDao walletDao();
    public abstract CategoryDao categoryDao();
    public abstract TagDao tagDao();
    public abstract SavingsActionDao savingsActionDao();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    AppDatabase.class, "moneys_database")
                    .fallbackToDestructiveMigration()
                    .addCallback(new Callback() {
                        @Override
                        public void onCreate(@NonNull SupportSQLiteDatabase db) {
                            super.onCreate(db);
                            Executors.newSingleThreadExecutor().execute(() -> {
                                AppDatabase database = getInstance(context);
                                // Insert default wallet
                                Wallet defaultWallet = new Wallet("Main Wallet");
                                defaultWallet.setIconRes(R.drawable.ic_wallet_1);
                                defaultWallet.setColor(0xFF558084);
                                database.walletDao().insert(defaultWallet);
                                
                                // Insert default categories
                                for (Category c : CategoryUtils.getDefaultCategories()) {
                                    database.categoryDao().insert(c);
                                }

                                // Insert default tags
                                String[] defaultTags = {
                                        "água", "aniversário", "auchan", "boardgames", "café/pastelaria", "CD", "cinema",
                                        "comissões", "concerto", "condomínio", "consultas", "continente", "decor", "DVD",
                                        "electricidade", "estacionamento", "exames", "férias", "frutaria", "gasolina",
                                        "grande electro", "internet", "IUC", "IVA", "lidl", "medicação", "mercado",
                                        "mercadona", "natal", "organisation", "passe", "pequeno electro", "pet food",
                                        "pet meds", "pet toys", "pingo doce", "portagens", "prestação crédito",
                                        "restaurante", "revisão", "roupa", "sapatos", "seguro carro", "seguro casa",
                                        "seguro pessoal", "steam", "streaming música", "teatro", "trinkets", "vet",
                                        "zapping"
                                };
                                for (String tagName : defaultTags) {
                                    database.tagDao().insert(new Tag(tagName, 0xFF808080));
                                }
                            });
                        }
                    })
                    .build();
        }
        return instance;
    }
}
package com.example.foundit.data;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.example.foundit.model.Item;
import com.example.foundit.util.PhotoStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Example reports inserted the first time the app runs, written the way people in Skopje would post them:
 * half in Cyrillic, half in Latin script. Seven of the ten have a photo (from assets/sample_photos,
 * see the README for credits). Dates are relative to the install time, so the app never looks stale in a demo.
 * The reporters are fictional: example.com addresses and 555 phone numbers.
 */
public final class SampleData {

    /** reporter_name of the version 2 sample rows (they had no email). */
    static final String LEGACY_REPORTER = "Found It community";

    /** Emails of the version 3 sample reporters, so an upgrade can replace those rows. */
    static final String[] LEGACY_SAMPLE_EMAILS = {
            "elena.stojanova@example.com", "marko.petrovski@example.com", "ivana.trajkovska@example.com",
            "bojan.nikolov@example.com", "sara.dimitrova@example.com", "filip.iliev@example.com",
            "mila.georgieva@example.com"
    };

    private static final long HOUR = 60L * 60 * 1000;
    private static final long DAY = 24 * HOUR;

    private SampleData() {
    }

    /** Builds the reports and copies their photos into app storage. */
    @WorkerThread
    public static List<Item> items(Context context) {
        long now = System.currentTimeMillis();
        List<Item> items = new ArrayList<>();

        // ---- Found ----
        items.add(sample(context, "Сив ранец со кафеави ремени",
                "Го најдов утрово исправен до тркалото на еден паркиран автомобил. Внатре има шише вода, "
                        + "полнач и тетратка. Ако е ваш, јавете се и кажете ми што уште има внатре.",
                Categories.BAGS, now - 3 * HOUR, "Паркингот на Средно Водно, кај жичницата",
                41.9733, 21.3946, Item.TYPE_FOUND, "backpack.webp",
                "Ана Митревска", "ana.mitrevska@example.com", "+389 70 555 0111"));

        items.add(sample(context, "Najden crn kozhen parichnik",
                "Go najdov na klupata na postojkata okolu 8 nautro. Vnatre ima licna karta i nekolku kartichki, "
                        + "pari nema. Pishete mi so ime i prezime pa kje proveram deka e vash.",
                Categories.WALLETS, now - DAY - 2 * HOUR, "Avtobuska postojka vo Karposh 4, kaj pazarot",
                42.0043, 21.3965, Item.TYPE_FOUND, "wallet.webp",
                "Dejan Ristovski", "dejan.ristovski@example.com", "+389 71 555 0112"));

        items.add(sample(context, "Клучеви од автомобил со приврзок пчеличка",
                "Беа на тревата покрај патеката за трчање, блиску до фонтаната. Клуч од Киа плус уште 5-6 "
                        + "клучеви од стан, на приврзокот има мала пчела. Ги чувам кај мене.",
                Categories.KEYS, now - DAY - 6 * HOUR, "Во Градски парк, кај фонтаната",
                42.0050, 21.4180, Item.TYPE_FOUND, "keys.webp",
                "Горан Јовановски", "goran.jovanovski@example.com", "+389 78 555 0113"));

        Item phone = sample(context, "Bel iPhone ostanat vo chitalnata",
                "Ostanat na masata vo chitalnata vo petok popladne, baterijata beshe skoro prazna. "
                        + "UPDATE: sopstvenichkata se javi i go zede, fala na site shto spodelija.",
                Categories.PHONES, now - 5 * DAY, "Univerzitetska biblioteka Sv. Kliment Ohridski, chitalna",
                41.9966, 21.4262, Item.TYPE_FOUND, "phone.webp",
                "Marija Koneska", "marija.koneska@example.com", "+389 75 555 0114");
        phone.setReturned(true);
        items.add(phone);

        items.add(sample(context, "Сина детска јакна со качулка",
                "Висеше на оградата на кејот, веројатно паднала од количка. Големина за 4-5 години, "
                        + "има лепенка со диносаурус на ракавот. Ја оставив кај чуварот на паркингот до мостот.",
                Categories.OTHER, now - 2 * DAY - 4 * HOUR, "Кејот на Вардар, кај Камениот мост",
                41.9978, 21.4334, Item.TYPE_FOUND, null,
                "Билјана Петковска", "biljana.petkovska@example.com", "+389 76 555 0115"));

        // ---- Lost ----
        items.add(sample(context, "Безжични слушалки во црна кутија",
                "Ги изгубив во сабота навечер, мислам дека ми испаднаа од џебот додека чекав во редот за "
                        + "кино. Кутијата е црна, пишува Fairphone. Наградата е ваша ако ги најдете!",
                Categories.ELECTRONICS, now - DAY - 9 * HOUR, "Сити Мол, кај влезот на киното",
                42.0045, 21.3914, Item.TYPE_LOST, "earbuds.webp",
                "Стефан Николовски", "stefan.nikolovski@example.com", "+389 70 555 0116"));

        items.add(sample(context, "Crna zhenska chanta so leopard remen",
                "Ja zaboraviv na stolot vo kafuleto preku pat od Medicinskiot fakultet, nekade okolu 14h. "
                        + "Mala crna chanta, remenot e so leopard shara. Vnatre mi se kluchevite od stan i naochari za vid. Ve molam javete se!!",
                Categories.BAGS, now - 7 * HOUR, "Kafule vo blizina na Medicinskiot fakultet",
                41.9905, 21.4128, Item.TYPE_LOST, "handbag.webp",
                "Teodora Spasovska", "teodora.spasovska@example.com", "+389 77 555 0117"));

        items.add(sample(context, "Розови очила за сонце",
                "Ги оставив на клупа на плоштадот во недела попладне. Рамката е проѕирно розова, стаклата "
                        + "се темни. Не се скапи, ама се подарок и многу ми значат.",
                Categories.ACCESSORIES, now - 3 * DAY, "Плоштад Македонија, кај фонтаната",
                41.9961, 21.4316, Item.TYPE_LOST, "sunglasses.webp",
                "Ивана Ташковска", "ivana.taskovska@example.com", "+389 72 555 0118"));

        items.add(sample(context, "Izguben indeks od FEIT",
                "Indeks vo sina plastichna futrola, najverojatno mi ispadna kaj vlezot vo ponedelnik nautro. "
                        + "Vnatre e i propusnicata za menza. Ako nekoj go najde neka mi pishe.",
                Categories.DOCUMENTS, now - 4 * DAY, "Kaj vlezot na FEIT",
                42.0046, 21.4093, Item.TYPE_LOST, null,
                "Aleksandar Velkov", "aleksandar.velkov@example.com", "+389 71 555 0119"));

        items.add(sample(context, "Siva torba za laptop",
                "Ja ostaviv na sedishteto vo 22-ka, se simnav na Centar i duri posle sfativ. Siva torba so "
                        + "laptop Lenovo i polnach, vo prednoto dzepche ima nalepnica od FINKI.",
                Categories.BAGS, now - 6 * DAY, "Avtobus br. 22, na relacija Aerodrom - Centar",
                null, null, Item.TYPE_LOST, null,
                "Nikola Stojkov", "nikola.stojkov@example.com", "+389 78 555 0120"));
        return items;
    }

    private static Item sample(Context context, String title, String description, String category, long date,
                               String location, @Nullable Double lat, @Nullable Double lng, String type,
                               @Nullable String photoAsset, String reporter, String email, String phone) {
        Item item = new Item(title, description, category, date, location, lat, lng, type);
        if (photoAsset != null) {
            item.setPhotoPath(PhotoStorage.importAsset(context, "sample_photos/" + photoAsset));
        }
        item.setReporterName(reporter);
        item.setReporterEmail(email);
        item.setReporterPhone(phone);
        item.setCreatedAt(date);
        return item;
    }
}

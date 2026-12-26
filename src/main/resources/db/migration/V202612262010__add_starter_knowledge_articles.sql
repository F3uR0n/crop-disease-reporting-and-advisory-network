-- Starter articles for the knowledge base, at least two for each crop, in English and Bangla.
-- They have no author: author_id is now optional and the page shows "General guide" instead of a name.
-- An article is skipped if an expert has already written one for the same crop and disease.

ALTER TABLE knowledge_articles MODIFY COLUMN author_id BIGINT NULL;

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Rice blast',
    'ধানের ব্লাস্ট রোগ',
    'Spindle-shaped spots on leaves with a grey or white centre and brown edge.
The neck of the panicle turns brown or black and may break.
Panicles with empty or half-filled grains.',
    'পাতায় চোখের মতো দাগ, মাঝখানে ছাই বা সাদা এবং কিনারা বাদামি।
শিষের গোড়া বাদামি বা কালো হয়ে ভেঙে পড়তে পারে।
শিষের দানা চিটা বা আধা পুষ্ট হয়।',
    'A fungus (Magnaporthe oryzae, also called Pyricularia oryzae).
Spreads fast with cool nights, warm days, long dew, cloudy weather and too much nitrogen.',
    'ছত্রাক (Magnaporthe oryzae বা Pyricularia oryzae)।
রাতে ঠান্ডা, দিনে গরম, দীর্ঘ সময় শিশির, মেঘলা আবহাওয়া এবং অতিরিক্ত ইউরিয়ায় দ্রুত ছড়ায়।',
    'Use healthy seed and varieties recommended for your area.
Split urea into several doses and do not use too much.
Keep water standing in the field when the disease is in the area.
Remove infected straw after harvest.',
    'সুস্থ বীজ এবং এলাকার জন্য সুপারিশকৃত জাত ব্যবহার করুন।
ইউরিয়া কয়েক কিস্তিতে দিন, অতিরিক্ত দেবেন না।
এলাকায় রোগ দেখা দিলে জমিতে পানি ধরে রাখুন।
ফসল কাটার পর আক্রান্ত খড় সরিয়ে ফেলুন।',
    'Stop top-dressing urea while the disease is active.
A registered fungicide such as tricyclazole can be used. Neck blast cannot be cured after it appears, so protection is needed before flowering.
Ask your local agriculture office and follow the dose on the label.',
    'রোগ থাকা অবস্থায় ইউরিয়া উপরিপ্রয়োগ বন্ধ রাখুন।
ট্রাইসাইক্লাজল জাতীয় অনুমোদিত ছত্রাকনাশক ব্যবহার করা যায়। শিষ ব্লাস্ট দেখা দেওয়ার পর সারানো যায় না, তাই ফুল আসার আগেই ব্যবস্থা নিতে হয়।
স্থানীয় কৃষি অফিসের পরামর্শ নিন এবং লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Rice'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'rice blast');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Bacterial blight',
    'ধানের ব্যাকটেরিয়াজনিত পাতা পোড়া রোগ',
    'Yellow to straw-coloured wavy streaks from the leaf tip and edges.
Leaves dry out and look burnt.
Young plants may wilt and die.',
    'পাতার আগা ও কিনারা থেকে হলুদ বা খড়ের রঙের ঢেউখেলানো দাগ নামে।
পাতা শুকিয়ে পোড়ার মতো দেখায়।
চারা গাছ নেতিয়ে মারা যেতে পারে।',
    'A bacterium (Xanthomonas oryzae pv. oryzae).
Enters through wounds after storms and heavy rain, and spreads with flood water. Too much nitrogen makes it worse.',
    'ব্যাকটেরিয়া (Xanthomonas oryzae pv. oryzae)।
ঝড়-বৃষ্টির পর পাতার ক্ষত দিয়ে ঢোকে এবং বন্যার পানিতে ছড়ায়। অতিরিক্ত ইউরিয়ায় বাড়ে।',
    'Grow tolerant varieties.
Use balanced fertiliser with enough potash.
Do not cut seedling tips when transplanting.
Keep the field drained and clear weeds and old stubble.',
    'সহনশীল জাত চাষ করুন।
পর্যাপ্ত পটাশসহ সুষম সার দিন।
রোপণের সময় চারার আগা কাটবেন না।
জমির পানি নিষ্কাশনের ব্যবস্থা রাখুন, আগাছা ও পুরনো নাড়া পরিষ্কার করুন।',
    'There is no chemical that reliably cures it. Fungicides do not work on bacteria.
Stop urea, drain the field for a few days and let the soil dry slightly.
Ask your local agriculture office about extra potash.',
    'নিশ্চিতভাবে সারানোর মতো কোনো ওষুধ নেই। ছত্রাকনাশক ব্যাকটেরিয়ার ওপর কাজ করে না।
ইউরিয়া বন্ধ রাখুন, কয়েক দিন জমির পানি বের করে মাটি হালকা শুকাতে দিন।
অতিরিক্ত পটাশ দেওয়ার বিষয়ে স্থানীয় কৃষি অফিসের পরামর্শ নিন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Rice'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'bacterial blight');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Sheath blight',
    'ধানের খোল পোড়া রোগ',
    'Oval grey-green spots on the leaf sheath near the water line.
Spots join and look like snake skin.
Lower leaves dry and plants may lodge.',
    'পানির স্তরের কাছে পাতার খোলে ডিম্বাকার ধূসর-সবুজ দাগ।
দাগ মিশে গোখরা সাপের চামড়ার মতো দেখায়।
নিচের পাতা শুকিয়ে যায়, গাছ হেলে পড়তে পারে।',
    'A fungus (Rhizoctonia solani) that lives in soil and stubble.
Grows in hot, humid weather, dense planting and high nitrogen.',
    'ছত্রাক (Rhizoctonia solani), যা মাটি ও নাড়ায় বেঁচে থাকে।
গরম ও আর্দ্র আবহাওয়া, ঘন রোপণ এবং বেশি ইউরিয়ায় বাড়ে।',
    'Keep proper spacing between hills.
Apply urea in split doses and use enough potash.
Remove floating debris after puddling and clear weeds.',
    'গোছার মাঝে সঠিক দূরত্ব রাখুন।
ইউরিয়া কিস্তিতে দিন এবং পর্যাপ্ত পটাশ ব্যবহার করুন।
কাদা করার পর ভাসমান আবর্জনা সরান এবং আগাছা পরিষ্কার করুন।',
    'Drain the field and let it dry for some days, then irrigate again.
If it keeps climbing up the plant, a registered fungicide such as hexaconazole, propiconazole or azoxystrobin can be sprayed on the lower part.
Follow the dose on the label.',
    'জমির পানি বের করে কয়েক দিন শুকান, তারপর আবার সেচ দিন।
রোগ ওপরের দিকে উঠতে থাকলে হেক্সাকোনাজল, প্রোপিকোনাজল বা অ্যাজোক্সিস্ট্রবিন জাতীয় অনুমোদিত ছত্রাকনাশক গাছের নিচের অংশে স্প্রে করা যায়।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Rice'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'sheath blight');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Late blight',
    'আলুর নাবি ধসা রোগ',
    'Dark, wet-looking patches on leaf tips and edges.
White mould under the leaf in the morning.
The whole field can turn black in a few days. Tubers get brown rot.',
    'পাতার আগা ও কিনারায় ভেজা কালচে দাগ।
সকালে পাতার নিচে সাদা ছত্রাক দেখা যায়।
কয়েক দিনেই পুরো জমি কালো হয়ে যেতে পারে। আলুতে বাদামি পচন ধরে।',
    'A fungus-like organism (Phytophthora infestans).
Spreads very fast in cool, foggy and wet weather.',
    'ছত্রাকসদৃশ জীবাণু (Phytophthora infestans)।
ঠান্ডা, কুয়াশাচ্ছন্ন ও ভেজা আবহাওয়ায় খুব দ্রুত ছড়ায়।',
    'Plant certified, healthy seed tubers.
Earth up well so tubers stay covered.
Avoid evening irrigation in foggy weather.
In long fog, spray a protective fungicide such as mancozeb before spots appear.',
    'প্রত্যয়িত সুস্থ বীজআলু লাগান।
ভালোভাবে মাটি তুলে দিন, যাতে আলু ঢাকা থাকে।
কুয়াশার সময় সন্ধ্যায় সেচ দেবেন না।
দীর্ঘ কুয়াশায় দাগ দেখা দেওয়ার আগেই ম্যানকোজেব জাতীয় প্রতিরোধক ছত্রাকনাশক স্প্রে করুন।',
    'Act the same day: stop irrigation and remove badly infected plants.
Mancozeb mixed with metalaxyl or cymoxanil is commonly used. Change the type of fungicide between sprays.
Cut the vines before harvest and lift tubers on a dry day.
Follow the dose on the label.',
    'সেদিনই ব্যবস্থা নিন: সেচ বন্ধ করুন, বেশি আক্রান্ত গাছ তুলে ফেলুন।
ম্যানকোজেবের সঙ্গে মেটালেক্সিল বা সাইমোক্সানিল মিশ্রিত ছত্রাকনাশক প্রচলিত। প্রতিবার একই ধরনের ওষুধ দেবেন না।
আলু তোলার আগে গাছ কেটে ফেলুন এবং শুকনো দিনে আলু তুলুন।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Potato'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'late blight');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Early blight',
    'আলুর আগাম ধসা রোগ',
    'Brown spots with rings, like a target, on older leaves.
Yellow area around the spots.
Leaves dry from the bottom of the plant upward.',
    'পুরনো পাতায় চক্রাকার বলয়যুক্ত বাদামি দাগ।
দাগের চারপাশ হলুদ হয়।
গাছের নিচ থেকে ওপরের দিকে পাতা শুকিয়ে যায়।',
    'A fungus (Alternaria solani) that survives in crop residue.
Attacks weak or ageing plants, often when nitrogen or water is short.',
    'ছত্রাক (Alternaria solani), যা ফসলের অবশিষ্টাংশে বেঁচে থাকে।
দুর্বল বা বয়স্ক গাছে বেশি হয়, বিশেষ করে সার বা পানির ঘাটতি হলে।',
    'Rotate with crops other than potato, tomato and brinjal.
Use balanced fertiliser and regular irrigation.
Remove and destroy old plants after harvest.',
    'আলু, টমেটো ও বেগুন ছাড়া অন্য ফসলের সঙ্গে শস্য পর্যায় করুন।
সুষম সার ও নিয়মিত সেচ দিন।
ফসল তোলার পর পুরনো গাছ সরিয়ে নষ্ট করুন।',
    'Remove infected lower leaves if there are few.
A registered fungicide such as mancozeb or difenoconazole can be sprayed when spots begin to spread.
Follow the dose on the label.',
    'কম আক্রান্ত হলে নিচের আক্রান্ত পাতা তুলে ফেলুন।
দাগ ছড়াতে শুরু করলে ম্যানকোজেব বা ডাইফেনোকোনাজল জাতীয় অনুমোদিত ছত্রাকনাশক স্প্রে করা যায়।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Potato'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'early blight');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Leaf curl virus',
    'টমেটোর পাতা কোঁকড়ানো রোগ',
    'Leaves curl upward, become small and turn yellow at the edges.
The plant stays short and bushy.
Flowers drop and few fruits form.',
    'পাতা ওপরের দিকে কুঁকড়ে ছোট হয় এবং কিনারা হলুদ হয়।
গাছ খাটো ও ঝোপালো থাকে।
ফুল ঝরে যায়, ফল কম হয়।',
    'A virus (tomato leaf curl virus) carried by whitefly.',
    'ভাইরাস (টমেটো লিফ কার্ল ভাইরাস), যা সাদামাছি ছড়ায়।',
    'Raise seedlings under fine net.
Use tolerant varieties.
Hang yellow sticky traps to catch whitefly.
Remove weeds around the field.',
    'সূক্ষ্ম জালের নিচে চারা তৈরি করুন।
সহনশীল জাত ব্যবহার করুন।
সাদামাছি ধরতে হলুদ আঠালো ফাঁদ ঝোলান।
জমির আশপাশের আগাছা পরিষ্কার করুন।',
    'An infected plant cannot be cured. Pull it out early and bury or burn it.
Control whitefly on the other plants with neem-based spray, or a registered insecticide advised by your local agriculture office.',
    'আক্রান্ত গাছ সারানো যায় না। শুরুতেই তুলে মাটিতে পুঁতে বা পুড়িয়ে ফেলুন।
বাকি গাছে সাদামাছি দমনে নিমভিত্তিক স্প্রে বা স্থানীয় কৃষি অফিসের পরামর্শে অনুমোদিত কীটনাশক দিন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Tomato'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'leaf curl virus');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Bacterial wilt',
    'টমেটোর ব্যাকটেরিয়াজনিত ঢলে পড়া রোগ',
    'The plant wilts suddenly while the leaves are still green.
The inside of the lower stem is brown.
A cut stem in clear water gives off a milky thread.',
    'পাতা সবুজ থাকা অবস্থাতেই গাছ হঠাৎ ঢলে পড়ে।
কাণ্ডের নিচের অংশের ভেতরটা বাদামি হয়।
কাটা কাণ্ড পরিষ্কার পানিতে রাখলে দুধের মতো সুতা বের হয়।',
    'A soil bacterium (Ralstonia solanacearum).
Enters through the roots. Hot, wet soil helps it, and irrigation water and tools spread it.',
    'মাটিবাহিত ব্যাকটেরিয়া (Ralstonia solanacearum)।
শিকড় দিয়ে ঢোকে। গরম ও ভেজা মাটিতে বাড়ে এবং সেচের পানি ও যন্ত্রপাতির মাধ্যমে ছড়ায়।',
    'Do not grow tomato, potato, brinjal or chilli on the same land one after another. Rotate with rice or maize.
Use raised beds with good drainage.
Plant grafted or tolerant seedlings where available.',
    'একই জমিতে পরপর টমেটো, আলু, বেগুন বা মরিচ চাষ করবেন না। ধান বা ভুট্টার সঙ্গে শস্য পর্যায় করুন।
উঁচু বেড ও ভালো পানি নিষ্কাশনের ব্যবস্থা রাখুন।
পাওয়া গেলে জোড় কলম বা সহনশীল চারা লাগান।',
    'There is no cure for a wilted plant. Remove it with its roots and soil, and do not leave it in the field.
Do not let water run from the infected spot to healthy plants.
Clean tools after use.',
    'ঢলে পড়া গাছ সারানো যায় না। শিকড় ও গোড়ার মাটিসহ তুলে জমির বাইরে ফেলুন।
আক্রান্ত জায়গার পানি সুস্থ গাছের দিকে যেতে দেবেন না।
কাজের পর যন্ত্রপাতি পরিষ্কার করুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Tomato'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'bacterial wilt');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Stem rot',
    'পাটের কাণ্ড পচা রোগ',
    'Brown to black patches on the stem, often starting at a leaf joint.
Tiny black dots on the patch.
Leaves fall and the plant may break or die.',
    'কাণ্ডে বাদামি থেকে কালো দাগ, সাধারণত পাতার গোড়া থেকে শুরু হয়।
দাগের ওপর ছোট ছোট কালো বিন্দু থাকে।
পাতা ঝরে যায়, গাছ ভেঙে বা মরে যেতে পারে।',
    'A fungus (Macrophomina phaseolina) carried by seed and soil.
Hot, humid weather, acidic soil, low potash and standing water make it worse.',
    'বীজ ও মাটিবাহিত ছত্রাক (Macrophomina phaseolina)।
গরম-আর্দ্র আবহাওয়া, অম্লীয় মাটি, পটাশের অভাব ও জলাবদ্ধতায় বাড়ে।',
    'Use healthy, treated seed.
Keep the field drained.
Use balanced fertiliser with potash. Lime helps in acidic soil.
Rotate with rice.',
    'সুস্থ ও শোধন করা বীজ ব্যবহার করুন।
জমির পানি নিষ্কাশনের ব্যবস্থা রাখুন।
পটাশসহ সুষম সার দিন। অম্লীয় মাটিতে চুন উপকারী।
ধানের সঙ্গে শস্য পর্যায় করুন।',
    'Pull out and burn infected plants.
Drain standing water.
If it spreads, a registered fungicide such as mancozeb or carbendazim can be sprayed at the base of the plants.
Follow the dose on the label.',
    'আক্রান্ত গাছ তুলে পুড়িয়ে ফেলুন।
জমে থাকা পানি বের করে দিন।
রোগ ছড়ালে ম্যানকোজেব বা কার্বেন্ডাজিম জাতীয় অনুমোদিত ছত্রাকনাশক গাছের গোড়ায় স্প্রে করা যায়।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Jute'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'stem rot');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Anthracnose',
    'পাটের শুকনো ক্ষত রোগ',
    'Yellow-brown sunken spots on the stem that later turn dark.
Spots join and the bark cracks, so fibre shows through.
Fibre becomes knotty and poor in quality.',
    'কাণ্ডে হলদে-বাদামি দেবে যাওয়া দাগ, পরে কালচে হয়।
দাগ মিশে ছাল ফেটে যায় ও আঁশ বেরিয়ে পড়ে।
আঁশে গিঁট থাকে এবং মান খারাপ হয়।',
    'A fungus (Colletotrichum species), mostly on white jute.
Carried by seed. Spreads in warm, continuously wet weather.',
    'ছত্রাক (Colletotrichum প্রজাতি), বেশি হয় দেশি পাটে।
বীজের মাধ্যমে আসে। উষ্ণ ও একটানা ভেজা আবহাওয়ায় ছড়ায়।',
    'Do not keep seed from infected plants.
Treat seed before sowing.
Thin plants to keep proper spacing and clear weeds.
Remove old plants after harvest.',
    'আক্রান্ত গাছ থেকে বীজ রাখবেন না।
বপনের আগে বীজ শোধন করুন।
গাছ পাতলা করে সঠিক দূরত্ব রাখুন এবং আগাছা পরিষ্কার করুন।
ফসল কাটার পর পুরনো গাছ সরিয়ে ফেলুন।',
    'Remove and burn infected plants early.
A registered fungicide such as mancozeb can be sprayed if spots spread in wet weather.
Follow the dose on the label.',
    'শুরুতেই আক্রান্ত গাছ তুলে পুড়িয়ে ফেলুন।
ভেজা আবহাওয়ায় দাগ ছড়ালে ম্যানকোজেব জাতীয় অনুমোদিত ছত্রাকনাশক স্প্রে করা যায়।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Jute'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'anthracnose');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Wheat blast',
    'গমের ব্লাস্ট রোগ',
    'Heads turn white from the infected point upward while the leaves stay green.
A dark mark on the stalk of the head.
Grains are small, shrivelled or missing.',
    'পাতা সবুজ থাকলেও আক্রান্ত স্থান থেকে শিষের ওপরের অংশ সাদা হয়ে যায়।
শিষের দণ্ডে কালচে দাগ থাকে।
দানা ছোট, কুঁচকানো বা একেবারে হয় না।',
    'A fungus (Magnaporthe oryzae, Triticum type). First seen in Bangladesh in 2016.
Warm and rainy weather at heading makes it severe.',
    'ছত্রাক (Magnaporthe oryzae, Triticum ধরন)। বাংলাদেশে প্রথম দেখা যায় ২০১৬ সালে।
শিষ বের হওয়ার সময় গরম ও বৃষ্টি হলে রোগ মারাত্মক হয়।',
    'Sow in the second half of November so heading avoids warm, wet days.
Grow a tolerant variety such as BARI Gom 33.
Use clean, treated seed and never seed from an infected field.',
    'নভেম্বরের দ্বিতীয়ার্ধে বপন করুন, যাতে শিষ বের হওয়ার সময় গরম ও বৃষ্টি এড়ানো যায়।
বারি গম ৩৩-এর মতো সহনশীল জাত চাষ করুন।
পরিষ্কার ও শোধিত বীজ ব্যবহার করুন, আক্রান্ত জমির বীজ কখনো নয়।',
    'White heads cannot be saved. Protection must be sprayed before the disease shows, around heading.
A registered fungicide that combines tebuconazole and trifloxystrobin is commonly advised.
Report a suspected case to your local agriculture office quickly.',
    'সাদা হয়ে যাওয়া শিষ বাঁচানো যায় না। রোগ দেখা দেওয়ার আগে, শিষ বের হওয়ার সময় প্রতিরোধক স্প্রে করতে হয়।
টেবুকোনাজল ও ট্রাইফ্লক্সিস্ট্রবিন মিশ্রিত অনুমোদিত ছত্রাকনাশক সাধারণত সুপারিশ করা হয়।
সন্দেহ হলে দ্রুত স্থানীয় কৃষি অফিসে জানান।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Wheat'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'wheat blast');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Leaf rust',
    'গমের পাতার মরিচা রোগ',
    'Small round orange-brown spots on the upper side of leaves.
The powder rubs off on your fingers like rust.
Leaves dry early and grains stay thin.',
    'পাতার ওপরের দিকে ছোট গোল কমলা-বাদামি দাগ।
আঙুলে ঘষলে মরিচার মতো গুঁড়া লাগে।
পাতা আগেই শুকিয়ে যায়, দানা চিকন হয়।',
    'A fungus (Puccinia triticina) spread by wind over long distances.
Mild temperature and dew on the leaves help it.',
    'ছত্রাক (Puccinia triticina), যা বাতাসে অনেক দূর ছড়ায়।
মৃদু তাপমাত্রা ও পাতায় শিশির থাকলে বাড়ে।',
    'Grow resistant varieties.
Sow on time, because late wheat suffers more.
Use balanced fertiliser and avoid too much urea.
Check leaves weekly from the booting stage.',
    'রোগ প্রতিরোধী জাত চাষ করুন।
সময়মতো বপন করুন, দেরিতে বোনা গমে ক্ষতি বেশি।
সুষম সার দিন, অতিরিক্ত ইউরিয়া নয়।
থোড় অবস্থা থেকে প্রতি সপ্তাহে পাতা দেখুন।',
    'If spots appear before the grain fills, a registered fungicide such as propiconazole or tebuconazole can be sprayed.
Spraying is not useful when the crop is almost ripe.
Follow the dose on the label.',
    'দানা পুষ্ট হওয়ার আগে দাগ দেখা দিলে প্রোপিকোনাজল বা টেবুকোনাজল জাতীয় অনুমোদিত ছত্রাকনাশক স্প্রে করা যায়।
ফসল প্রায় পেকে গেলে স্প্রে করে লাভ নেই।
লেবেলের মাত্রা মেনে চলুন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Wheat'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'leaf rust');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Shoot and fruit borer',
    'বেগুনের ডগা ও ফল ছিদ্রকারী পোকা',
    'Young shoots droop and dry.
Small holes in fruits, often closed with insect waste.
The inside of the fruit is eaten and rots.',
    'কচি ডগা ঢলে পড়ে শুকিয়ে যায়।
ফলে ছোট ছিদ্র, অনেক সময় পোকার মলে বন্ধ থাকে।
ফলের ভেতরটা খাওয়া ও পচা থাকে।',
    'The caterpillar of a moth (Leucinodes orbonalis).
The moth lays eggs on shoots, flowers and young fruits. Growing brinjal again and again on the same land increases it.',
    'এক ধরনের মথের কীড়া (Leucinodes orbonalis)।
মথ ডগা, ফুল ও কচি ফলে ডিম পাড়ে। একই জমিতে বারবার বেগুন চাষ করলে আক্রমণ বাড়ে।',
    'Cut and destroy drooping shoots every week.
Use pheromone traps for the male moths.
Remove old brinjal plants and stubble near the field.
Approved Bt brinjal varieties resist this insect.',
    'প্রতি সপ্তাহে ঢলে পড়া ডগা কেটে নষ্ট করুন।
পুরুষ মথ ধরতে ফেরোমন ফাঁদ ব্যবহার করুন।
জমির কাছের পুরনো বেগুন গাছ ও গোড়া সরিয়ে ফেলুন।
অনুমোদিত বিটি বেগুনের জাত এই পোকা প্রতিরোধ করে।',
    'Pick and destroy infested fruits and shoots. Do not leave them on the ground.
Spray insecticide only if damage keeps rising. Use one advised by your local agriculture office, not repeated sprays of the same product.
Wait the number of days on the label before selling or eating the fruit.',
    'আক্রান্ত ফল ও ডগা তুলে নষ্ট করুন, মাটিতে ফেলে রাখবেন না।
ক্ষতি বাড়তে থাকলেই কেবল কীটনাশক দিন। স্থানীয় কৃষি অফিসের পরামর্শ অনুযায়ী দিন, একই ওষুধ বারবার নয়।
লেবেলে লেখা দিন পার হওয়ার আগে ফল বিক্রি বা খাবেন না।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Brinjal'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'shoot and fruit borer');

INSERT INTO knowledge_articles (crop_id, author_id, disease_name_en, disease_name_bn, symptoms_en, symptoms_bn,
    causes_en, causes_bn, prevention_en, prevention_bn, treatment_en, treatment_bn,
    status, published_at, created_at, updated_at)
SELECT c.id, NULL,
    'Little leaf',
    'বেগুনের ক্ষুদে পাতা রোগ',
    'New leaves are very small, soft and pale.
Many short branches make the plant look like a bush.
Few or no flowers and fruits.',
    'নতুন পাতা খুব ছোট, নরম ও ফ্যাকাশে হয়।
অনেক ছোট ডাল বের হয়ে গাছ ঝোপের মতো দেখায়।
ফুল ও ফল কম হয় বা হয় না।',
    'A phytoplasma, a germ similar to bacteria, carried by leafhoppers (jassids).',
    'ফাইটোপ্লাজমা নামের ব্যাকটেরিয়াসদৃশ জীবাণু, যা জ্যাসিড বা পাতা ফড়িং ছড়ায়।',
    'Plant healthy seedlings.
Control leafhoppers from the seedling stage.
Remove weeds and old brinjal plants where the insects live.',
    'সুস্থ চারা লাগান।
চারা অবস্থা থেকেই জ্যাসিড পোকা দমন করুন।
পোকার আশ্রয় হয় এমন আগাছা ও পুরনো বেগুন গাছ সরিয়ে ফেলুন।',
    'An infected plant does not recover. Pull it out and destroy it early.
Protect the other plants from leafhoppers with neem-based spray, or a registered insecticide advised by your local agriculture office.',
    'আক্রান্ত গাছ ভালো হয় না। শুরুতেই তুলে নষ্ট করুন।
বাকি গাছকে জ্যাসিড থেকে রক্ষা করতে নিমভিত্তিক স্প্রে বা স্থানীয় কৃষি অফিসের পরামর্শে অনুমোদিত কীটনাশক দিন।',
    'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM crops c
WHERE c.name_en = 'Brinjal'
  AND NOT EXISTS (SELECT 1 FROM knowledge_articles a WHERE a.crop_id = c.id AND LOWER(a.disease_name_en) = 'little leaf');

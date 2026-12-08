package africa.samaki.marketplace.model;

import java.util.*;

public class AfricanFisheries {

    public static class CountryData {
        private final String name;
        private final String code;
        private final String flag;
        private final String region;
        private final List<String> fishingGrounds;
        private final List<String> landingSites;
        private final List<String> keySpecies;

        public CountryData(String name, String code, String flag, String region,
                           List<String> fishingGrounds, List<String> landingSites, List<String> keySpecies) {
            this.name = name;
            this.code = code;
            this.flag = flag;
            this.region = region;
            this.fishingGrounds = fishingGrounds;
            this.landingSites = landingSites;
            this.keySpecies = keySpecies;
        }

        public String getName() { return name; }
        public String getCode() { return code; }
        public String getFlag() { return flag; }
        public String getRegion() { return region; }
        public List<String> getFishingGrounds() { return fishingGrounds; }
        public List<String> getLandingSites() { return landingSites; }
        public List<String> getKeySpecies() { return keySpecies; }
    }

    private static final List<CountryData> COUNTRIES = new ArrayList<>();
    private static final Map<String, CountryData> COUNTRY_MAP = new HashMap<>();

    static {
        // ================= EAST AFRICA =================
        add("Kenya", "KE", "\uD83C\uDDF0\uD83C\uDDEA", "East Africa",
                List.of(
                        "Lake Victoria",
                        "Indian Ocean",
                        "Lake Turkana",
                        "Lake Naivasha",
                        "Lake Baringo",
                        "Tana River & Hydro Dams",
                        "Aquaculture Cages & Ponds"
                ),
                List.of(
                        "Dunga Beach (Kisumu)",
                        "Mbita Point Pier (Homa Bay)",
                        "Sindo Landing Beach (Homa Bay)",
                        "Usenge Beach (Siaya)",
                        "Luanda Kotieno (Siaya)",
                        "Port Victoria (Busia)",
                        "Muhuru Bay (Migori)",
                        "Old Port Mombasa (Mombasa)",
                        "Malindi Old Port (Kilifi)",
                        "Kilifi Creek Landing (Kilifi)",
                        "Watamu Jetty (Kilifi)",
                        "Shimoni Jetty (Kwale)",
                        "Lamu Jetty (Lamu)",
                        "Kipini Landing Beach (Tana River)",
                        "Kalokol Pier (Turkana)",
                        "Loiyangalani (Turkana)",
                        "Kamere Beach (Naivasha)",
                        "Kampi ya Samaki (Baringo)",
                        "Masinga Dam Pier (Embu)",
                        "Sagana Aquaculture Hub (Kirinyaga)"
                ),
                List.of(
                        "Nile Tilapia (Ngege)",
                        "Nile Perch (Mbuta)",
                        "Omena (Silver Cyprinid)",
                        "Indian Ocean Red Snapper",
                        "African Catfish (Kamongo)",
                        "Yellowfin Tuna",
                        "Kingfish (Nguru)",
                        "Tiger Prawns & Crabs",
                        "Spiny Lobster",
                        "Rainbow Trout"
                ));

        add("Tanzania", "TZ", "\uD83C\uDDF9\uD83C\uDDFF", "East Africa",
                List.of("Lake Victoria", "Lake Tanganyika", "Lake Nyasa (Malawi)", "Indian Ocean", "Zanzibar Channel", "Mafia Island Waters"),
                List.of("Mwanza South Harbor", "Dar es Salaam Fish Market", "Tanga Port", "Kigoma Port", "Bagamoyo Pier", "Chake Chake (Pemba)", "Malindi Zanzibar"),
                List.of("Nile Perch", "Tilapia", "Lake Tanganyika Sardines (Kapenta/Dagaa)", "Red Snapper", "Yellowfin Tuna", "Giant Tiger Prawns", "Lobster"));

        add("Uganda", "UG", "\uD83C\uDDFA\uD83C\uDDEC", "East Africa",
                List.of("Lake Victoria", "Lake Kyoga", "Lake Albert", "Lake Edward", "Lake George", "River Nile Basin"),
                List.of("Ggaba Landing Site (Kampala)", "Kasenyi Pier (Entebbe)", "Butiaba Pier (Lake Albert)", "Jinja Pier", "Rwenshama Landing Site"),
                List.of("Nile Perch", "Nile Tilapia", "Mukene (Silver Cyprinid)", "African Catfish (Semutundu)", "Tigerfish", "Bagrus Catfish"));

        add("Rwanda", "RW", "\uD83C\uDDF7\uD83C\uDDFC", "East Africa",
                List.of("Lake Kivu", "Lake Muhazi", "Lake Mugesera"),
                List.of("Gisenyi (Rubavu) Pier", "Kibuye (Karongi) Pier", "Cyangugu (Rusizi) Pier", "Muhazi Eastern Landing"),
                List.of("Isambaza (Lake Kivu Sardine)", "Nile Tilapia", "African Catfish"));

        add("Burundi", "BI", "\uD83C\uDDE7\uD83C\uDDEE", "East Africa",
                List.of("Lake Tanganyika", "Lake Cohoha", "Lake Rweru"),
                List.of("Port de Bujumbura", "Rumonge Fishery Port", "Nyanza-Lac Landing Pier"),
                List.of("Ndakala (Tanganyika Sardine)", "Mukeke", "Tilapia", "Lates stappersii"));

        add("Somalia", "SO", "\uD83C\uDDF8\uD83C\uDDF4", "East Africa",
                List.of("Indian Ocean (Somali Basin)", "Gulf of Aden"),
                List.of("Mogadishu Port", "Kismayo Fishing Wharf", "Berbera Port", "Bosaso Fishery Jetty", "Eyl Beach"),
                List.of("Yellowfin Tuna", "Swordfish", "Spanish Mackerel", "Spiny Lobster", "Red Snapper", "Grouper"));

        add("Ethiopia", "ET", "\uD83C\uDDEA\uD83C\uDDF9", "East Africa",
                List.of("Lake Tana", "Lake Ziway", "Lake Chamo", "Lake Awassa", "Lake Abaya"),
                List.of("Bahir Dar Pier", "Ziway Fish Market Wharf", "Arba Minch Pier", "Hawassa Lakeside Market"),
                List.of("Nile Tilapia", "African Catfish", "Barbus", "Nile Perch"));

        add("Djibouti", "DJ", "\uD83C\uDDE9\uD83C\uDDEF", "East Africa",
                List.of("Gulf of Tadjoura", "Red Sea", "Bab-el-Mandeb Strait"),
                List.of("Port de Pêche de Djibouti", "Obock Landing Pier", "Tadjoura Waterfront"),
                List.of("Kingfish", "Yellowfin Tuna", "Emperor", "Grouper", "Barracuda"));

        add("Eritrea", "ER", "\uD83C\uDDEA\uD83C\uDDF7", "East Africa",
                List.of("Red Sea", "Dahlak Archipelago Waters"),
                List.of("Massawa Port", "Assab Fishing Pier", "Dahlak Kebir Jetty"),
                List.of("Red Sea Snapper", "Spanish Mackerel", "Grouper", "Prawns", "Lizardfish"));

        add("Seychelles", "SC", "\uD83C\uDDF8\uD83C\uDDE8", "East Africa",
                List.of("Western Indian Ocean (Mahé Plateau)", "Amirantes Bank"),
                List.of("Victoria Fishing Port (Mahé)", "Baie Sainte Anne (Praslin)", "La Passe (La Digue)"),
                List.of("Yellowfin Tuna", "Skipjack Tuna", "Red Snapper (Bourgeois)", "Jobfish", "Grouper"));

        add("Mauritius", "MU", "\uD83C\uDDF2\uD83C\uDDFA", "East Africa",
                List.of("Western Indian Ocean", "Nazareth Bank", "Saya de Malha Bank"),
                List.of("Port Louis Fishing Port", "Trou Fanfaron Basin", "Mahebourg Waterfront", "Grand Baie"),
                List.of("Yellowfin Tuna", "Dorado (Mahi-Mahi)", "Wahoo", "Red Snapper", "Capitaine"));

        add("Madagascar", "MG", "\uD83C\uDDF2\uD83C\uDDEC", "East Africa",
                List.of("Mozambique Channel", "Indian Ocean (Eastern Coast)"),
                List.of("Port de Toamasina (Tamatave)", "Port de Mahajanga (Majunga)", "Toliara Wharf", "Antsiranana Bay", "Nosy Be Pier"),
                List.of("Tiger Prawns (Camarón)", "Yellowfin Tuna", "Spiny Lobster", "Grouper", "Sea Cucumber", "Trevally"));

        add("Comoros", "KM", "\uD83C\uDDF0\uD83C\uDDF2", "East Africa",
                List.of("Mozambique Channel", "Indian Ocean"),
                List.of("Port de Moroni (Grande Comore)", "Port de Mutsamudu (Anjouan)", "Fomboni Beach (Mohéli)"),
                List.of("Yellowfin Tuna", "Skipjack", "Sailfish", "Wahoo", "Reef Fish"));

        add("South Sudan", "SS", "\uD83C\uDDF8\uD83C\uDDF8", "East Africa",
                List.of("Sudd Wetlands", "White Nile River", "Bahr el Ghazal Basin"),
                List.of("Juba Nile River Pier", "Bor Riverfront Pier", "Malakal Fishery Wharf"),
                List.of("Nile Tilapia", "Nile Perch", "African Catfish", "Heterotis niloticus"));

        // ================= WEST AFRICA =================
        add("Nigeria", "NG", "\uD83C\uDDF3\uD83C\uDDEC", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Niger Delta Waters", "Lake Chad Basin", "Lagos Lagoon", "Niger & Benue Rivers"),
                List.of("Victoria Island Fishery Wharf (Lagos)", "Port Harcourt Marine Base", "Warri Waterfront Pier", "Calabar Marina", "Epe Lagoon Fish Market"),
                List.of("Atlantic Croaker", "Giant Tiger Prawns", "Catfish (Clarias)", "Tilapia", "Bonga Shad", "Barracuda", "Sole"));

        add("Ghana", "GH", "\uD83C\uDDEC\uD83C\uDDED", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Lake Volta"),
                List.of("Tema Fishing Harbour", "Jamestown Fish Landing (Accra)", "Elmina Fishery Pier", "Sekondi-Takoradi Wharf", "Yeji Pier (Lake Volta)"),
                List.of("Red Snapper", "Cassava Croaker", "Volta Tilapia", "Skipjack Tuna", "Sardinella (Herring)", "Mackerel", "Shrimp"));

        add("Senegal", "SN", "\uD83C\uDDF8\uD83C\uDDF3", "West Africa",
                List.of("Atlantic Ocean", "Senegal River", "Saloum Delta", "Casamance River"),
                List.of("Soumbédioune Beach (Dakar)", "Port de Pêche de Saint-Louis", "Mbour Fishery Pier", "Kayar Landing Beach", "Joal-Fadiouth Wharf"),
                List.of("Thiof (White Grouper)", "Sardinella", "Octopus", "Cuttlefish", "Sole", "Red Mullet", "Shrimp"));

        add("Côte d'Ivoire", "CI", "\uD83C\uDDE8\uD83C\uDDEE", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Lake Kossou", "Ébrié Lagoon"),
                List.of("Port de Pêche d'Abidjan", "Port de San-Pédro", "Sassandra Fishing Pier", "Grand-Bassam Landing Site"),
                List.of("Yellowfin Tuna", "Skipjack", "Sardinella", "Croaker (Capitaine de Mer)", "Lagoon Tilapia", "Shrimp"));

        add("Cameroon", "CM", "\uD83C\uDDE8\uD83C\uDDF2", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Wouri Estuary", "Lake Chad Basin", "Sanaga River"),
                List.of("Youpwè Fishing Pier (Douala)", "Limbe Down Beach", "Kribi Fishery Wharf", "Idenau Beach Pier"),
                List.of("Cameroon Ghost Shrimp", "Atlantic Croaker", "Catfish", "Tilapia", "Bonga Shad", "Threadfin (Polydactylus)"));

        add("Sierra Leone", "SL", "\uD83C\uDDF8\uD83C\uDDF1", "West Africa",
                List.of("Atlantic Ocean", "Sherbro River Estuary", "Sierra Leone River Estuary"),
                List.of("Tombo Fishing Beach (Freetown)", "Goderich Landing Pier", "Bonthe Island Wharf", "Shenge Landing Site"),
                List.of("Bonga Shad", "Herring", "Snapper", "Ladyfish", "Barracuda", "Crayfish / Shrimp"));

        add("Liberia", "LR", "\uD83C\uDDF1\uD83C\uDDF7", "West Africa",
                List.of("Atlantic Ocean", "Mesurado River", "Saint Paul River"),
                List.of("West Point Fishery Wharf (Monrovia)", "Buchanan Fishing Pier", "Harper Port Pier", "Greenville Wharf"),
                List.of("Atlantic Croaker", "Cavalla (Jack Mackerel)", "Red Snapper", "Barracuda", "Lobster", "Shrimp"));

        add("The Gambia", "GM", "\uD83C\uDDEC\uD83C\uDDF2", "West Africa",
                List.of("Atlantic Ocean", "River Gambia Estuary"),
                List.of("Tanji Fishing Beach", "Bakau Fish Pier", "Gunjur Fishery Landing", "Brikama Wharf", "Banjul Fishing Port"),
                List.of("Ladyfish", "Red Snapper", "Bonga Shad", "Sardinella", "Butterfish", "Tiger Shrimp"));

        add("Benin", "BJ", "\uD83C\uDDE7\uD83C\uDDEF", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Lake Nokoué", "Porto-Novo Lagoon"),
                List.of("Port de Pêche de Cotonou", "Ganvié Water Market Pier", "Grand-Popo Beach Wharf"),
                List.of("Croaker", "Tilapia (Akpavi)", "Catfish", "Sardinella", "Crabs", "Lagoon Shrimp"));

        add("Togo", "TG", "\uD83C\uDDF9\uD83C\uDDEC", "West Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)", "Lake Togo"),
                List.of("Nouveau Port de Pêche de Lomé", "Aného Beach Wharf", "Togoville Pier"),
                List.of("Sardinella", "Mackerel", "Sea Bream", "Tilapia", "Catfish", "Shrimp"));

        add("Guinea", "GN", "\uD83C\uDDEC\uD83C\uDDF3", "West Africa",
                List.of("Atlantic Ocean", "Rio Nuñez Estuary"),
                List.of("Port de Boulbinet (Conakry)", "Port de Kamsar", "Port de Boffa", "Téminètaye Landing Pier"),
                List.of("Croaker", "Sole", "Cuttlefish", "Grouper", "Snapper", "White Shrimp"));

        add("Guinea-Bissau", "GW", "\uD83C\uDDEC\uD83C\uDDFC", "West Africa",
                List.of("Atlantic Ocean", "Bijagós Archipelago Waters", "Geba River"),
                List.of("Port de Pêche de Bissau (Pidjiguiti)", "Bubaque Island Wharf", "Cacheu Pier"),
                List.of("Red Snapper", "Sole", "Octopus", "Shrimp", "Cuttlefish", "Croaker"));

        add("Mauritania", "MR", "\uD83C\uDDF2\uD83C\uDDF7", "West Africa",
                List.of("Atlantic Ocean (Banc d'Arguin)", "Cap Blanc Waters", "Senegal River Border"),
                List.of("Port Autonome de Nouadhibou", "Marché de Poisson de Nouakchott Pier", "Baie du Lévrier"),
                List.of("Octopus (Poulpe)", "Cuttlefish", "Sardines", "Hake", "Sea Bream", "Horse Mackerel", "Lobster"));

        add("Cape Verde", "CV", "\uD83C\uDDE8\uD83C\uDDF8", "West Africa",
                List.of("Atlantic Ocean (Cape Verde Archipelago)", "São Vicente Shelf"),
                List.of("Porto Grande (Mindelo, São Vicente)", "Cais da Praia (Santiago)", "Palmeira Pier (Sal)", "Sal Rei (Boa Vista)"),
                List.of("Yellowfin Tuna", "Skipjack", "Bigeye Tuna", "Wahoo (Serra)", "Mackerel", "Spiny Lobster"));

        add("Mali", "ML", "\uD83C\uDDF2\uD83C\uDDF1", "West Africa",
                List.of("Niger River Inland Delta", "Lake Débo", "Sankarani River / Sélingué Dam"),
                List.of("Port de Mopti", "Ségou River Pier", "Koulikoro Port", "Sélingué Fishery Landing"),
                List.of("Capitaine (Nile Perch)", "Tilapia", "African Catfish (Clarias)", "Heterotis niloticus"));

        add("Niger", "NE", "\uD83C\uDDF3\uD83C\uDDEA", "West Africa",
                List.of("Niger River Basin", "Lake Chad Basin (Western Fringe)"),
                List.of("Niamey Riverfront Wharf", "Gaya Fishery Pier", "Diffa Lakefront Landing"),
                List.of("Nile Tilapia", "African Catfish", "Capitaine", "Labeo"));

        add("Burkina Faso", "BF", "\uD83C\uDDE7\uD83C\uDDEB", "West Africa",
                List.of("Lake Kompienga", "Lake Bagré", "Mouhoun (Black Volta) River"),
                List.of("Kompienga Fishery Landing Pier", "Bagré Dam Pier", "Sourou Valley Fishery"),
                List.of("Tilapia", "African Catfish", "Heterotis", "Clarias"));

        // ================= NORTH AFRICA =================
        add("Egypt", "EG", "\uD83C\uDDF8\uD83C\uDDEC", "North Africa",
                List.of("Mediterranean Sea", "Red Sea", "Lake Nasser", "River Nile Basin", "Lake Manzala", "Lake Burullus"),
                List.of("Anfoushi Fishing Port (Alexandria)", "Port Said Fishery Wharf", "Hurghada Red Sea Marina", "Aswan High Dam Pier", "Damietta Port", "Suez Fishing Pier"),
                List.of("European Sea Bass (Qarous)", "Gilthead Sea Bream (Dourada)", "Red Sea Grouper (Nagil)", "Nile Tilapia (Bolti)", "Mullet (Bouri)", "Red Sea Prawns"));

        add("Morocco", "MA", "\uD83C\uDDF2\uD83C\uDDE6", "North Africa",
                List.of("Atlantic Ocean (Canary Current Upwelling)", "Mediterranean Sea", "Strait of Gibraltar"),
                List.of("Port d'Agadir", "Port de Casablanca", "Port de Dakhla", "Port de Safi", "Port de Tan-Tan", "Port de Tanger Med", "Essaouira"),
                List.of("European Sardines (Sardina pilchardus)", "Atlantic Mackerel", "Anchovy", "Octopus", "Hake", "Sea Bream", "Swordfish"));

        add("Tunisia", "TN", "\uD83C\uDDF9\uD83C\uDDF3", "North Africa",
                List.of("Mediterranean Sea", "Gulf of Gabès", "Gulf of Tunis", "Gulf of Hammamet"),
                List.of("Port de Pêche de Sfax", "Port de Bizerte", "Port de Kelibia", "Port de Mahdia", "Port de Tabarka", "Zarzis Fishing Pier"),
                List.of("Bluefin Tuna", "Sea Bream (Dorade)", "Sea Bass (Loup de Mer)", "Royal Red Shrimp", "Octopus", "Sardines"));

        add("Algeria", "DZ", "\uD83C\uDDF9\uD83C\uDDE7", "North Africa",
                List.of("Mediterranean Sea (Algerian Basin)"),
                List.of("Port de Pêche d'Alger", "Port d'Oran", "Port d'Annaba", "Port de Bou Haroun", "Port de Ghazaouet", "Béjaïa Port"),
                List.of("Sardines", "Swordfish (Espadon)", "Bluefin Tuna", "Hake (Merlu)", "Red Mullet (Rouget)", "Prawns (Crevettes)"));

        add("Libya", "LY", "\uD83C\uDDF1\uD83C\uDDFE", "North Africa",
                List.of("Mediterranean Sea (Gulf of Sirte)"),
                List.of("Tripoli Fishing Harbour", "Benghazi Port Marina", "Misrata Fishery Pier", "Al Khoms Fishing Port"),
                List.of("Bluefin Tuna", "Grouper (Cherne)", "Sea Bream", "Swordfish", "Red Mullet", "Shrimp"));

        add("Sudan", "SD", "\uD83C\uDDF8\uD83C\uDDE9", "North Africa",
                List.of("Red Sea", "River Nile Basin", "Lake Nubia"),
                List.of("Port Sudan Fishing Pier", "Suakin Historic Harbor", "Wadi Halfa Pier (Lake Nubia)"),
                List.of("Coral Trout / Grouper (Najil)", "Spanish Mackerel", "Emperor", "Nile Tilapia", "Nile Perch"));

        // ================= SOUTHERN AFRICA =================
        add("South Africa", "ZA", "\uD83C\uDDFF\uD83C\uDDE6", "Southern Africa",
                List.of("Atlantic Ocean (Benguela Upwelling)", "Indian Ocean (Agulhas Current)", "Cape of Good Hope Marine Shelf"),
                List.of("Cape Town Harbour", "Hout Bay Fishing Harbour", "Durban Bay Pier", "Port Elizabeth (Gqeberha) Port", "Saldanha Bay", "Mossel Bay Pier"),
                List.of("Cape Hake (Merluccius capensis)", "Kingklip", "Snoek", "Cape Rock Lobster (Kreef)", "Yellowtail", "Pilchards", "Squid (Chokka)"));

        add("Namibia", "NA", "\uD83C\uDDF3\uD83C\uDDE6", "Southern Africa",
                List.of("Atlantic Ocean (Benguela Marine Ecosystem)"),
                List.of("Walvis Bay Fishing Port", "Lüderitz Harbour Pier"),
                List.of("Cape Hake (Deep Sea)", "Monkfish", "Horse Mackerel", "Orange Roughy", "Pilchards", "Rock Lobster", "Cape Snoek"));

        add("Mozambique", "MZ", "\uD83C\uDDF2\uD83C\uDDFF", "Southern Africa",
                List.of("Mozambique Channel (Indian Ocean)", "Lake Cahora Bassa", "Lake Niassa (Malawi)"),
                List.of("Porto de Pesca de Maputo", "Porto da Beira", "Baía de Nacala", "Porto de Pemba", "Songo Pier (Cahora Bassa)", "Angoche Pier"),
                List.of("Giant Tiger Prawns", "White Prawns", "Yellowfin Tuna", "Kapenta (Cahora Bassa Sardine)", "Red Snapper", "Crayfish", "Grouper"));

        add("Angola", "AO", "\uD83C\uDDE6\uD83C\uDDF4", "Southern Africa",
                List.of("Atlantic Ocean (Angola Current & Benguela Front)"),
                List.of("Ilha de Luanda Fishing Pier", "Porto do Lobito", "Baía Farta (Benguela)", "Porto do Namibe", "Soyo Port Pier"),
                List.of("Horse Mackerel (Carapau)", "Sardinella", "Cape Hake", "Red Snapper (Cachucho)", "Deep Sea Crab", "Shrimp"));

        add("Malawi", "MW", "\uD83C\uDDF2\uD83C\uDDFC", "Southern Africa",
                List.of("Lake Malawi (Lake Nyasa)", "Lake Malombe", "Shire River Basin"),
                List.of("Nkhata Bay Landing Pier", "Mangochi Boma Beach", "Salima Senga Bay Pier", "Nkhotakota Wharf", "Cape Maclear Fishery"),
                List.of("Chambo (Oreochromis karongae)", "Usipa (Lake Sardine)", "Mpasa (Lake Salmon)", "Kampango Catfish", "Ndunduma"));

        add("Zambia", "ZM", "\uD83C\uDDFF\uD83C\uDDF2", "Southern Africa",
                List.of("Lake Kariba", "Lake Tanganyika (Southern Tip)", "Lake Bangweulu", "Lake Mweru", "Kafue River Basin"),
                List.of("Siavonga Pier (Lake Kariba)", "Mpulungu Harbour (Lake Tanganyika)", "Samfya Beach (Lake Bangweulu)", "Nchelenge Pier (Lake Mweru)"),
                List.of("Kapenta (Tanganyika/Kariba Sardine)", "Bukabuka (Lates mariae)", "Bream / Tilapia", "Tigerfish", "Catfish (Mulamba)"));

        add("Zimbabwe", "ZW", "\uD83C\uDDFF\uD83C\uDDFC", "Southern Africa",
                List.of("Lake Kariba", "Zambezi River Basin", "Lake Chivero"),
                List.of("Kariba Town Bream Bay Pier", "Binga Fishery Wharf", "Msuna Zambezi Camp Pier", "Andora Harbour"),
                List.of("Kapenta (Limnothrissa miodon)", "Kariba Bream (Tilapia)", "Tigerfish", "Vundu Catfish", "Barbel"));

        add("Botswana", "BW", "\uD83C\uDDE7\uD83C\uDDFC", "Southern Africa",
                List.of("Okavango Delta", "Chobe River", "Lake Ngami"),
                List.of("Maun Waterfront Landing", "Kasane Chobe River Pier", "Sehitwa (Lake Ngami)"),
                List.of("Three-Spot Tilapia", "Sharptooth Catfish", "Tigerfish", "Nembwe (Yellow-Belly Bream)"));

        // ================= CENTRAL AFRICA =================
        add("Democratic Republic of Congo", "CD", "\uD83C\uDDE8\uD83C\uDDF9", "Central Africa",
                List.of("Lake Tanganyika", "Lake Albert", "Lake Kivu", "Congo River Basin", "Atlantic Ocean (Muanda Coast)"),
                List.of("Port de Kalemie (Lake Tanganyika)", "Port d'Uvira", "Muanda Atlantic Fishery Wharf", "Goma Pier (Lake Kivu)", "Port de Mbandaka"),
                List.of("Mikebuka (Giant Cichlid)", "Ndakala (Tanganyika Sardine)", "Congo River Capitaine", "Tilapia", "Electric Catfish"));

        add("Republic of the Congo", "CG", "\uD83C\uDDE8\uD83C\uDDEC", "Central Africa",
                List.of("Atlantic Ocean", "Congo River Basin", "Kouilou River"),
                List.of("Port de Pêche de Pointe-Noire", "Beach de Brazzaville Pier", "Makotipoko Riverfront"),
                List.of("Atlantic Croaker", "Sardinella", "Threadfin", "Capitaine", "Congo River Catfish", "Shrimp"));

        add("Gabon", "GA", "\uD83C\uDDEC\uD83C\uDDF6", "Central Africa",
                List.of("Atlantic Ocean", "Komo Estuary", "Ogooué River Basin"),
                List.of("Port-Môle (Libreville)", "Port de Pêche de Port-Gentil", "Lambarene River Wharf"),
                List.of("Capitaine (Threadfin)", "Red Snapper", "Yellowfin Tuna", "Sole", "Barracuda", "Giant Coastal Prawns"));

        add("Equatorial Guinea", "GQ", "\uD83C\uDDEC\uD83C\uDDF6", "Central Africa",
                List.of("Atlantic Ocean (Gulf of Guinea)", "Bioko Island Shelf"),
                List.of("Puerto de Malabo (Bioko)", "Puerto de Bata (Continental)", "Luba Pier"),
                List.of("Yellowfin Tuna", "Red Snapper", "Atlantic Croaker", "Spanish Mackerel", "Shrimp"));

        add("São Tomé and Príncipe", "ST", "\uD83C\uDDF8\uD83C\uDDF9", "Central Africa",
                List.of("Gulf of Guinea (Atlantic Ocean)"),
                List.of("Praia Gambôa (São Tomé)", "Porto de Santo António (Príncipe)", "Neves Fishing Pier"),
                List.of("Flying Fish (Peixe Voador)", "Yellowfin Tuna", "Wahoo", "Sailfish", "Swordfish", "Grouper"));

        add("Chad", "TD", "\uD83C\uDDF9\uD83C\uDDE9", "Central Africa",
                List.of("Lake Chad", "Chari River", "Logone River"),
                List.of("Bol Pier (Lake Chad)", "N'Djamena Chari Riverfront", "Mani Fishery Landing"),
                List.of("Capitaine (Nile Perch)", "Nile Tilapia", "African Catfish (Clarias)", "Heterotis"));

        add("Central African Republic", "CF", "\uD83C\uDDE8\uD83C\uDDF1", "Central Africa",
                List.of("Ubangi River", "Sangha River", "Chari River Basin"),
                List.of("Port Amont de Bangui", "Port de Mobaye", "Nola Riverfront Pier"),
                List.of("Ubangi Capitaine", "Catfish", "Tilapia", "Distichodus"));
    }

    private static void add(String name, String code, String flag, String region,
                            List<String> grounds, List<String> landingSites, List<String> keySpecies) {
        CountryData data = new CountryData(name, code, flag, region, grounds, landingSites, keySpecies);
        COUNTRIES.add(data);
        COUNTRY_MAP.put(name.toLowerCase(), data);
    }

    public static List<CountryData> getAllCountries() {
        return Collections.unmodifiableList(COUNTRIES);
    }

    public static List<String> getAllCountryNames() {
        List<String> names = new ArrayList<>();
        for (CountryData c : COUNTRIES) {
            names.add(c.getName());
        }
        return names;
    }

    public static CountryData getCountry(String name) {
        if (name == null) return null;
        return COUNTRY_MAP.get(name.trim().toLowerCase());
    }

    public static List<String> getGroundsForCountry(String name) {
        CountryData c = getCountry(name);
        return (c != null) ? c.getFishingGrounds() : List.of("Lake Victoria", "Indian Ocean", "Atlantic Ocean", "River Basin");
    }

    public static List<String> getLandingSitesForCountry(String name) {
        CountryData c = getCountry(name);
        return (c != null) ? c.getLandingSites() : List.of("Commercial Fishery Pier", "Central Dock");
    }

    public static List<String> getMajorBasins() {
        return List.of(
                "Lake Victoria",
                "Indian Ocean",
                "Lake Turkana",
                "Lake Naivasha",
                "Lake Baringo",
                "Tana River & Hydro Dams",
                "Aquaculture Cages & Ponds",
                "Lake Tanganyika",
                "Atlantic Ocean (Gulf of Guinea)",
                "Atlantic Ocean (Benguela Current)",
                "Mediterranean Sea",
                "Red Sea"
        );
    }

    public static List<String> getKenyaBasins() {
        CountryData kenya = getCountry("Kenya");
        return kenya != null ? kenya.getFishingGrounds() : List.of(
                "Lake Victoria", "Indian Ocean", "Lake Turkana", "Lake Naivasha", "Lake Baringo"
        );
    }

    public static List<String> getKenyaLandingHubs() {
        return List.of(
                "Dunga Beach",
                "Mbita",
                "Homa Bay",
                "Usenge",
                "Port Victoria",
                "Mombasa",
                "Malindi",
                "Kilifi",
                "Shimoni",
                "Lamu",
                "Kalokol",
                "Naivasha",
                "Sagana"
        );
    }

    public static class KenyaSpeciesItem {
        private final String name;
        private final String localName;
        private final String filterKeyword;
        private final String waters;
        private final String summary;

        public KenyaSpeciesItem(String name, String localName, String filterKeyword, String waters, String summary) {
            this.name = name;
            this.localName = localName;
            this.filterKeyword = filterKeyword;
            this.waters = waters;
            this.summary = summary;
        }

        public String getName() { return name; }
        public String getLocalName() { return localName; }
        public String getFilterKeyword() { return filterKeyword; }
        public String getWaters() { return waters; }
        public String getSummary() { return summary; }
    }

    public static List<KenyaSpeciesItem> getKenyaFishCatalogue() {
        return List.of(
                new KenyaSpeciesItem("Nile Tilapia", "Ngege", "Tilapia", "Lake Victoria, Naivasha, Turkana & Cage Farms", "Whole fresh, gutted & scaled, and lake-cage harvested tilapia."),
                new KenyaSpeciesItem("Nile Perch", "Mbuta", "Perch", "Lake Victoria (Kisumu, Mbita, Homa Bay) & Lake Turkana", "Jumbo whole fish and thick white-meat fillets ready for cold-chain transit."),
                new KenyaSpeciesItem("Silver Cyprinid", "Omena / Dagaa", "Omena", "Lake Victoria (Usenge, Mbita, Muhuru Bay, Sindo)", "Sun-dried rack-cured and sand-free Omena in wholesale sacks."),
                new KenyaSpeciesItem("Red Snapper & Reef Fish", "Changu / Tafi", "Snapper", "Kenyan Indian Ocean (Mombasa, Malindi, Kilifi, Shimoni, Lamu)", "Line-caught coastal red snapper, rabbitfish, and grouper from coral reefs."),
                new KenyaSpeciesItem("Yellowfin Tuna & Kingfish", "Jodari / Nguru", "Tuna", "Deep-Sea Kenya Coast (Malindi, Watamu, Shimoni, Lamu)", "Offshore pelagic steaks and whole fish for hotels, exporters, and wholesalers."),
                new KenyaSpeciesItem("African Catfish", "Kamongo / Clarias", "Catfish", "Lake Victoria, Tana Basin & Kenyan Fish Ponds", "Live, fresh, and smoked mudfish & catfish from capture and pond farms."),
                new KenyaSpeciesItem("Coastal Prawns, Crab & Lobster", "Kamba / Kaa", "Prawn", "Kilifi Creek, Lamu Archipelago, Malindi & Shimoni", "Fresh estuarine tiger prawns, mud crabs, and spiny lobster."),
                new KenyaSpeciesItem("Farmed Cage Tilapia & Trout", "Cage & Highland Fish", "Trout", "Nyeri, Kirinyaga, Sagana, Kisumu & Siaya Cages", "Traceable aquaculture harvests directly from certified fish cages and ponds.")
        );
    }

    public static String getCurrencyForCountry(String country) {
        if (country == null) return "KES";
        return switch (country.trim().toLowerCase()) {
            case "kenya" -> "KES";
            case "uganda" -> "UGX";
            case "tanzania" -> "TZS";
            case "rwanda" -> "RWF";
            case "ghana" -> "GHS";
            case "nigeria" -> "NGN";
            case "south africa" -> "ZAR";
            case "egypt" -> "EGP";
            case "morocco" -> "MAD";
            case "senegal", "côte d'ivoire", "ivory coast", "benin", "togo" -> "XOF";
            case "cameroon", "gabon", "republic of the congo" -> "XAF";
            case "mozambique" -> "MZN";
            case "ethiopia" -> "ETB";
            default -> "USD";
        };
    }

    public static String getDialCodeForCountry(String country) {
        if (country == null) return "+254";
        return switch (country.trim().toLowerCase()) {
            case "kenya" -> "+254";
            case "uganda" -> "+256";
            case "tanzania" -> "+255";
            case "rwanda" -> "+250";
            case "ghana" -> "+233";
            case "nigeria" -> "+234";
            case "south africa" -> "+27";
            case "egypt" -> "+20";
            case "senegal" -> "+221";
            case "ethiopia" -> "+251";
            case "morocco" -> "+212";
            default -> "+254";
        };
    }

    public static List<String> getPaymentProvidersForCountry(String country) {
        if (country == null) return List.of("MPESA_DARAJA", "AIRTEL_MONEY");
        return switch (country.trim().toLowerCase()) {
            case "kenya" -> List.of("MPESA_DARAJA", "AIRTEL_MONEY", "PAYSTACK");
            case "tanzania" -> List.of("MPESA_DARAJA", "AIRTEL_MONEY");
            case "uganda", "rwanda" -> List.of("MTN_MOMO", "AIRTEL_MONEY");
            case "ghana" -> List.of("MTN_MOMO", "PAYSTACK", "AIRTEL_MONEY");
            case "nigeria" -> List.of("PAYSTACK", "SANDBOX_SIMULATOR");
            default -> List.of("PAYSTACK", "SANDBOX_SIMULATOR");
        };
    }

    public static class GeoHub {
        private final String name;
        private final String region;
        private final String county;
        private final double latitude;
        private final double longitude;

        public GeoHub(String name, String region, String county, double latitude, double longitude) {
            this.name = name;
            this.region = region;
            this.county = county;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public String getName() { return name; }
        public String getRegion() { return region; }
        public String getCounty() { return county; }
        public double getLatitude() { return latitude; }
        public double getLongitude() { return longitude; }
    }

    private static final List<GeoHub> KENYA_GEO_HUBS = List.of(
            new GeoHub("Nairobi", "Nairobi Metro", "Nairobi", -1.2864, 36.8172),
            new GeoHub("Kisumu / Dunga Beach", "Nyanza & Lake Victoria", "Kisumu", -0.1450, 34.7380),
            new GeoHub("Mbita Point", "Nyanza & Lake Victoria", "Homa Bay", -0.4310, 34.2050),
            new GeoHub("Homa Bay", "Nyanza & Lake Victoria", "Homa Bay", -0.5273, 34.4571),
            new GeoHub("Sindo", "Nyanza & Lake Victoria", "Homa Bay", -0.5411, 34.1656),
            new GeoHub("Usenge / Siaya", "Nyanza & Lake Victoria", "Siaya", -0.0717, 34.0411),
            new GeoHub("Luanda Kotieno", "Nyanza & Lake Victoria", "Siaya", -0.1819, 34.2944),
            new GeoHub("Muhuru Bay / Migori", "Nyanza & Lake Victoria", "Migori", -0.9853, 34.0919),
            new GeoHub("Port Victoria / Busia", "Western Kenya", "Busia", 0.0972, 33.9722),
            new GeoHub("Kakamega", "Western Kenya", "Kakamega", 0.2827, 34.7519),
            new GeoHub("Bungoma", "Western Kenya", "Bungoma", 0.5635, 34.5606),
            new GeoHub("Mombasa Old Port", "Coast Region", "Mombasa", -4.0583, 39.6789),
            new GeoHub("Malindi Old Port", "Coast Region", "Kilifi", -3.2192, 40.1169),
            new GeoHub("Kilifi Creek", "Coast Region", "Kilifi", -3.6305, 39.8499),
            new GeoHub("Watamu", "Coast Region", "Kilifi", -3.3526, 40.0176),
            new GeoHub("Shimoni / Kwale", "Coast Region", "Kwale", -4.6475, 39.3811),
            new GeoHub("Lamu Jetty", "Coast Region", "Lamu", -2.2717, 40.9020),
            new GeoHub("Kipini / Tana River", "Coast Region", "Tana River", -2.5250, 40.5269),
            new GeoHub("Kalokol / Lake Turkana", "Rift Valley", "Turkana", 3.5186, 35.8511),
            new GeoHub("Loiyangalani", "Rift Valley", "Marsabit", 2.7486, 36.7167),
            new GeoHub("Naivasha / Kamere", "Rift Valley", "Nakuru", -0.7836, 36.3536),
            new GeoHub("Kampi ya Samaki / Baringo", "Rift Valley", "Baringo", 0.6258, 36.0267),
            new GeoHub("Nakuru", "Rift Valley", "Nakuru", -0.3031, 36.0800),
            new GeoHub("Eldoret", "Rift Valley", "Uasin Gishu", 0.5143, 35.2698),
            new GeoHub("Kitale", "Rift Valley", "Trans Nzoia", 1.0157, 35.0062),
            new GeoHub("Sagana / Kirinyaga", "Central & Mt. Kenya", "Kirinyaga", -0.6680, 37.2067),
            new GeoHub("Nyeri", "Central & Mt. Kenya", "Nyeri", -0.4167, 36.9500),
            new GeoHub("Kiambu / Thika", "Central & Mt. Kenya", "Kiambu", -1.0332, 37.0693),
            new GeoHub("Masinga Dam / Embu", "Eastern & Lower Tana", "Embu", -0.8920, 37.5900),
            new GeoHub("Machakos", "Eastern & Lower Tana", "Machakos", -1.5177, 37.2634),
            new GeoHub("Meru", "Eastern & Lower Tana", "Meru", 0.0463, 37.6559),
            new GeoHub("Garissa", "North Eastern", "Garissa", -0.4532, 39.6461)
    );

    public static List<String> getKenyanRegions() {
        return List.of(
                "Nyanza & Lake Victoria",
                "Coast Region",
                "Rift Valley",
                "Central & Mt. Kenya",
                "Western Kenya",
                "Nairobi Metro",
                "Eastern & Lower Tana",
                "North Eastern"
        );
    }

    public static List<GeoHub> getKenyaGeoHubs() {
        return KENYA_GEO_HUBS;
    }

    public static GeoHub findGeoHub(String text) {
        if (text == null || text.isBlank()) return null;
        String q = text.trim().toLowerCase(Locale.ROOT);
        for (GeoHub hub : KENYA_GEO_HUBS) {
            String hName = hub.getName().toLowerCase(Locale.ROOT);
            String hCounty = hub.getCounty().toLowerCase(Locale.ROOT);
            if (hName.equals(q) || hCounty.equals(q) || q.contains(hCounty) || hName.contains(q)) {
                return hub;
            }
            for (String token : hName.split("[/,()]")) {
                String t = token.trim();
                if (t.length() >= 4 && q.contains(t)) {
                    return hub;
                }
            }
        }
        return null;
    }

    public static String inferRegion(String landingSite, String county, String fishingGround, String country) {
        GeoHub hub = findGeoHub(county);
        if (hub == null) hub = findGeoHub(landingSite);
        if (hub != null) return hub.getRegion();
        if (fishingGround != null) {
            String fg = fishingGround.toLowerCase(Locale.ROOT);
            if (fg.contains("victoria")) return "Nyanza & Lake Victoria";
            if (fg.contains("indian") || fg.contains("coast")) return "Coast Region";
            if (fg.contains("turkana") || fg.contains("naivasha") || fg.contains("baringo")) return "Rift Valley";
            if (fg.contains("tana") || fg.contains("masinga")) return "Eastern & Lower Tana";
            if (fg.contains("aquaculture") || fg.contains("cage") || fg.contains("pond")) return "Central & Mt. Kenya";
        }
        if (country != null && !country.equalsIgnoreCase("Kenya")) {
            CountryData cd = getCountry(country);
            return cd != null ? cd.getRegion() : country;
        }
        return "Kenya";
    }

    public static String inferCounty(String landingSite, String fishingGround) {
        GeoHub hub = findGeoHub(landingSite);
        if (hub != null) return hub.getCounty();
        if (fishingGround != null) {
            String fg = fishingGround.toLowerCase(Locale.ROOT);
            if (fg.contains("victoria")) return "Kisumu";
            if (fg.contains("indian")) return "Mombasa";
            if (fg.contains("turkana")) return "Turkana";
            if (fg.contains("naivasha")) return "Nakuru";
            if (fg.contains("baringo")) return "Baringo";
        }
        return null;
    }

    public static double[] resolveCoordinates(String sellingLocation, String landingSite, String county, String fishingGround, String country) {
        for (String candidate : new String[]{sellingLocation, landingSite, county, fishingGround}) {
            GeoHub hub = findGeoHub(candidate);
            if (hub != null) {
                return new double[]{hub.getLatitude(), hub.getLongitude()};
            }
        }
        if (country != null) {
            String c = country.trim().toLowerCase(Locale.ROOT);
            return switch (c) {
                case "tanzania" -> new double[]{-4.8769, 29.6267}; // Kigoma / Lake Tanganyika
                case "uganda" -> new double[]{0.2474, 32.6331};    // Ggaba / Kampala
                case "rwanda" -> new double[]{-1.7028, 29.2564};   // Gisenyi
                case "nigeria" -> new double[]{6.4281, 3.4219};    // Lagos
                case "senegal" -> new double[]{14.6774, -17.4480}; // Dakar
                case "egypt" -> new double[]{31.2116, 29.8825};    // Alexandria
                case "south africa" -> new double[]{-33.9036, 18.4209}; // Cape Town
                default -> new double[]{-1.2864, 36.8172};         // Nairobi fallback
            };
        }
        return new double[]{-1.2864, 36.8172};
    }

    /** Haversine great-circle distance in kilometers. */
    public static double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public static void populateListingLocationAndDistance(Listing l, Double buyerLat, Double buyerLng) {
        if (l == null) return;
        if (l.getRegion() == null || l.getRegion().isBlank()) {
            l.setRegion(inferRegion(l.getLandingSite(), l.getCounty(), l.getFishingGround(), l.getCountry()));
        }
        if (l.getCounty() == null || l.getCounty().isBlank()) {
            l.setCounty(inferCounty(l.getLandingSite(), l.getFishingGround()));
        }
        if (l.getLatitude() == null || l.getLongitude() == null) {
            double[] coords = resolveCoordinates(l.getSellingLocation(), l.getLandingSite(), l.getCounty(), l.getFishingGround(), l.getCountry());
            l.setLatitude(coords[0]);
            l.setLongitude(coords[1]);
        }
        if (buyerLat != null && buyerLng != null && l.getLatitude() != null && l.getLongitude() != null) {
            l.setDistanceKm(calculateDistanceKm(buyerLat, buyerLng, l.getLatitude(), l.getLongitude()));
        } else {
            l.setDistanceKm(null);
        }
    }
}

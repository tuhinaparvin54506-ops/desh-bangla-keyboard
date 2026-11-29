package com.deshbangla.keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * শব্দ সাজেশন ও অটো-কারেক্টের জন্য শব্দের তালিকা।
 * EN = ইংরেজি জনপ্রিয় শব্দ, BL = Banglish (ইংরেজি অক্ষরে বাংলা) শব্দ, BN = বাংলা শব্দ।
 * তালিকায় আগের শব্দ বেশি জনপ্রিয় ধরা হয়। নতুন শব্দ যোগ করতে চাইলে নিচের লেখার শেষে স্পেস দিয়ে লিখুন।
 */
public final class WordList {

    private WordList() {
    }

    private static final String[] EN_CHUNKS = {
        "the be to of and a in that have i it for not on with he as you do at this but his by from they we say her she or an will my one all would there their what so up out if about who get which go me when make can like time no just him know take people into year your good some could them see other than then now look only come its over think also back after use two how our work first well way even new want because any these give day most us is are was were been has had did does said made came went took saw knew got put let still find tell ask need feel try leave call keep show hear play run move live believe hold bring happen write provide sit stand lose pay meet include continue set learn change lead understand watch follow stop create speak read allow add spend grow open walk win offer remember love consider appear buy wait serve die send expect build stay fall cut reach kill remain great little own old right big high different small large next early young important few public bad same able long much many such more less best better last real sure free full hard late easy clear close strong possible whole special ready simple sorry happy nice hello hi hey thanks thank please yes okay ok welcome goodbye bye morning evening night afternoon today tomorrow yesterday tonight week month weekend monday tuesday wednesday thursday friday saturday sunday january february march april may june july august september october november december above across again against ago almost along already always among another anyone anything anyway around away before behind below beside between beyond both during each either enough especially every everyone everything except far fine forward further here however indeed inside instead later least maybe might must neither never nobody none nothing often once others outside perhaps quite rather really seem several should since someone something sometimes somewhere soon though through together toward under until upon usually very whether while within without home house school office city country world life family friend friends mother father brother sister son daughter wife husband child children man woman men women boy girl baby student teacher doctor market shop store room door window table chair bed kitchen garden road street car bus train plane bike phone mobile computer laptop internet email message text number name address money price cost cheap expensive bank card cash food water tea coffee milk rice bread egg eggs fish meat chicken fruit apple banana mango orange vegetable potato tomato onion sugar salt oil breakfast lunch dinner hungry thirsty eat drink cook book books paper pen pencil bag box picture photo video music song movie film game games story news letter page word words line list question answer problem idea reason result part place point case fact thing things group company business project plan team meeting class lesson exam",
        "test marks sleep wake dream tired busy sick health hospital medicine pain hate wish hope miss care mind heart soul feeling sad angry afraid lonely excited surprised worried proud glad coming going gone doing done making taking taken giving given getting being having saying telling told asking asked looking looked working worked playing played using used trying tried calling called where why whom whose three four five six seven eight nine ten eleven twelve twenty thirty forty fifty hundred thousand million second third red blue green yellow black white pink purple brown gray grey color colour light dark bright down left front top bottom side middle center end begin beginning start finish although unless whenever wherever whatever whoever therefore otherwise meanwhile accept account act action activity age agree air alone amount animal area arm art attention available ball beautiful beat bill bird bit body born break burn camera capital captain carry catch cause century certain chance character check choice church clean clothes cloud cold college common community condition control cool corner correct count couple course cover cross crowd cry culture cup customer dance danger date deal death decide deep degree describe design detail develop difference difficult direction discuss distance doubt draw dress drive drop dry earth east education effect effort enjoy enter entire environment event evidence exactly example experience explain express eye face fail fair fast fear field fight figure fill final finger fire flat floor flower fly foot force foreign forest forget form fresh future gas gift glass god gold government grass ground guess guy hair half hand hang hat head heat heavy help hide history hit hot hour huge human hurry hurt ice image imagine increase information interest island join journey judge jump kind king knowledge lady land language laugh law lay level lie lift limit link listen local lock lone lot low machine main major map mark marry master match matter meaning measure member memory mention method mile mistake modern moment moon mountain mouth nation nature near neck nearly network note notice object ocean officer opinion order paint pair parent park party pass past pattern peace perfect period person pick piece plant plastic pleasure pocket poor popular position power practice prepare present president press pretty prevent prince private prize process produce product program promise protect prove pull purpose push quality quarter queen quick quiet race radio rain raise range rate reading record reduce region relation religion remove repeat report represent rest return rich ride ring rise river rock roll root rose round rule safe sail sand save scene science sea season seat secret section seed sell sense sentence separate series service share sharp sheet shine ship shoe shoot shore short shoulder shout shut sign signal silver single skill skin sky slow smell smile smoke snow social soft soldier solution somebody sort sound south space speed spell spread spring square stage star state station step stone storm straight strange stream strength strike study style subject success sudden suffer suggest summer sun support surface surprise swim system tail talk",
        "tall taste tax teach tear telephone television temperature tend term thick thin thought throw ticket tie tiny tip title tone tool tooth topic total touch tour tower town track trade traffic travel tree trip trouble truck true trust truth turn twice uncle unit usual valley value various visit voice vote wall war warm wash waste wave wear weather weight west wet wheel wide wild wind wine winter wire wise wonder wood worry worth wrong yard yet zero absolutely actually adventure agency amazing ancient apartment apology appreciate arrive attack attend awesome awful beach bedroom birthday boring borrow bother bridge brilliant brush camp cancel candy careful celebrate chocolate choose cinema classroom clever climb clock collect comfortable complete confirm congratulations contact conversation cookie cousin crazy daily dangerous decision delicious delivery dentist direct disappointed discover dollar download earlier easily empty encourage engineer envelope escape everybody exciting exercise explore fantastic fashion favorite festival finally flight following forever forgive fortunately friendly funny furniture gentle gently gorgeous grandfather grandmother guest handsome hardly healthy holiday honest honestly hopefully impossible incredible interested interesting invite jealous kindly lately library luckily luggage lovely manager marriage midnight mirror monkey mostly museum nearby necessary neighbour nervous normal notebook nowadays nurse opposite organize outdoor package painting parents password patient personally pleasant politely possibly prefer pretend probably properly quickly quietly reaction receive recently relax remind replace respond restaurant rubbish sandwich schedule seriously shopping shower silly simply sincerely sleepy slowly smart snack softly someday spelling stranger stupid suddenly suitable supper surely sweater swimming terrible theatre thoughtful toothbrush tourist traditional translate trousers umbrella uncomfortable unfortunately university unusual upstairs vacation village visitor wallet wardrobe warning website wedding whisper wonderful youth"
    };

    private static final String[] BL_CHUNKS = {
        "ami tumi tui apni se tara amra tomra apnara amar tomar tor apnar tar tader amader tomader apnader ke ki keno kothay kothai kokhon kemon kemone kivabe kibhabe koto kon kar kake kader ekhon tokhon jokhon kokhono kokhonoi sobsomoy somoy din raat sokal bikal dupur shondha kal aj agamikal gotokal ekhane okhane sekhane ekhanei kothao keu kichu kichui shob shobai sobai ache achi achen acho nai nei hobe hoy hoyeche hoyechilo hocche holo hote hoite chai chaite chay chaibo jabo jai jaw jan gelo gese gechi gechilo asho ashi ashbo esho esheche eshechilo dekho dekhi dekhbo dekhe dekhlam dekhlo bolo boli bolbo bolchi bolen bole bolchilo bolechilo shono shuni shunlam shunbo korbo kori korchi koro koren kore korechi korechilo korte korle khabo khai kheyechi kheyecho khelbo khelchi porbo pori porchi porte porle ghumabo ghumai ghumachhi likhbo likhi likhechi likhchi pathabo pathai pathiyechi niye nibo nilam nao dibo dei dilam dao diye bhalo bhaloi bhalobashi bhalobasha kharap sundor sundori valo bhul thik thikache thikase accha acha hae haa ha na naki kintu tobe tarpor tarpore tahole tai karon jodi jodio ar ebong ba othoba tobuo abar aro onek onekei ektu khub khubi beshi kom bhishon shundor ekdom ekebare prai sudhu shudhu matro bondhu bondhura bhai bhaiya apu apa baba ma abbu ammu dada dadi nana nani chacha chachi mama mami khala khalu fufu jamai bou bor meye chele baccha shishu bari ghor basha school college university office kaj kam kajer chakri taka poisha dokan bazar bazare hat gari bus rickshaw train launch rasta pani chaa cha bhat roti dal torkari mach mangsho dim fol khobor korcho korchen korchis jachho jachchen dhonnobad dhonyobad shukriya salam assalamualaikum walaikumassalam shubho shubhokamona shuvo shokal ratri khoda hafez allah ishwar rob lagbe lage laglo lagche pari parbo parchi parina parbona parle jani janina janbo jante bujhi bujhte bujhlam bujhechi tomake amake take apnake shesh shuru majhe majhkhane upore niche samne pichone pashe kache dure bhetore bhitore baire rag dukkho shukh anondo bhoy lojja ghum khide pipasha kosto byatha shanti prem mon moner"
    };

    private static final String[] BN_CHUNKS = {
        "আমি তুমি তুই আপনি সে তারা আমরা তোমরা আপনারা আমার তোমার তোর আপনার তার তাদের আমাদের তোমাদের আপনাদের এই এটা এটি ওটা সেটা এখানে ওখানে সেখানে কোথায় কোথাও কখন কেন কীভাবে কিভাবে কত কোন কে কী কি কার কাকে আছে আছি আছেন আছো নেই নাই হবে হয় হয়েছে হয়েছিল হচ্ছে হলো হতে হই হও হন যাবো যাব যাই যাও যান গেল গেছে গিয়েছি গিয়েছিল আসবো আসব আসি আসো আসুন এসো এসেছে এসেছিল দেখো দেখি দেখব দেখে দেখলাম বলো বলি বলব বলছি বলেন বলে বললাম শোনো শুনি শুনলাম শুনব করবো করব করি করছি করো করেন করে করেছি করেছিল করতে করলে খাবো খাই খেয়েছি খেলব পড়ব পড়ি পড়ছি পড়তে ঘুমাব ঘুমাই লিখব লিখি লিখেছি পাঠাব পাঠাই নিয়ে নেব নিলাম নাও দেব দিই দিলাম দাও দিয়ে ভালো ভালোবাসি ভালোবাসা খারাপ সুন্দর সুন্দরী ভুল ঠিক ঠিকআছে আচ্ছা হ্যাঁ না নাকি কিন্তু তবে তারপর তাহলে তাই কারণ যদি যদিও আর এবং বা অথবা তবুও আবার আরও অনেক অনেকে একটু খুব বেশি কম ভীষণ একদম একেবারে প্রায় শুধু মাত্র বন্ধু বন্ধুরা ভাই ভাইয়া আপু আপা বাবা মা আব্বু আম্মু দাদা দাদি নানা নানি চাচা চাচি মামা মামি খালা খালু ফুফু বউ বর মেয়ে ছেলে বাচ্চা শিশু মানুষ লোক বাড়ি ঘর বাসা স্কুল কলেজ বিশ্ববিদ্যালয় অফিস কাজ চাকরি টাকা পয়সা দোকান বাজার হাট গাড়ি বাস রিকশা ট্রেন লঞ্চ রাস্তা পানি চা ভাত রুটি ডাল তরকারি মাছ মাংস ডিম ফল সকাল বিকাল দুপুর সন্ধ্যা রাত আজ কাল আজকে কালকে গতকাল আগামীকাল এখন তখন যখন কখনো সবসময় সময় দিন সপ্তাহ মাস বছর শুভ শুভেচ্ছা শুভকামনা রাত্রি ধন্যবাদ স্বাগতম আসসালামুআলাইকুম ওয়ালাইকুমআসসালাম আল্লাহ ঈশ্বর খোদা হাফেজ কেমন খবর কিছু কিছুই সব সবাই কেউ কেউই কোনো কোনোদিন কোনোভাবে জানি জানো জানেন জানব জানতে বুঝি বুঝলাম বুঝেছি বুঝতে পারি পারব পারছি পারবো লাগবে লাগে লাগছে চাই চাইলে চায় চাইব চেষ্টা সাহায্য সমস্যা সমাধান প্রশ্ন উত্তর কথা কথাবার্তা গল্প গান সিনেমা ছবি বই খাতা কলম রাগ দুঃখ সুখ আনন্দ ভয় লজ্জা ঘুম ক্ষুধা তৃষ্ণা কষ্ট ব্যথা শান্তি প্রেম মন মনে হৃদয় স্বপ্ন আশা বাংলাদেশ ভারত ঢাকা চট্টগ্রাম সিলেট খুলনা রাজশাহী বরিশাল রংপুর কলকাতা বাংলা ইংরেজি হিন্দি আরবি স্বাস্থ্য হাসপাতাল ডাক্তার ওষুধ জ্বর সর্দি কাশি মাথা পেট প্রথম দ্বিতীয় তৃতীয় এক দুই তিন চার পাঁচ ছয় সাত আট নয় দশ শত হাজার লক্ষ কোটি উপর নিচে সামনে পিছনে পাশে কাছে দূরে ভেতরে বাইরে মাঝে শুরু শেষ লাল নীল সবুজ হলুদ কালো সাদা গোলাপি বেগুনি বাদামি অভিনন্দন জন্মদিন বিয়ে ঈদ পূজা উৎসব ছুটি পরীক্ষা ফলাফল ক্লাস শিক্ষক ছাত্র ছাত্রী মোবাইল ফোন কম্পিউটার ইন্টারনেট ফেসবুক হোয়াটসঅ্যাপ ভিডিও মেসেজ কল নম্বর নাম ঠিকানা পাসওয়ার্ড দেশ সরকার নির্বাচন ভোট আইন বিচার পুলিশ সেনা জনগণ সমাজ রাজনীতি অর্থনীতি শিক্ষা সংস্কৃতি প্রয়োজন গুরুত্বপূর্ণ সম্ভব অসম্ভব সত্যি মিথ্যা সহজ কঠিন নতুন পুরোনো বড় ছোট লম্বা ছোট্ট আপনাকে তোমাকে তোকে আমাকে তাকে তাদেরকে আমাদেরকে দুঃখিত মাফ ক্ষমা সরি প্লিজ অবশ্যই নিশ্চয়ই হয়তো সম্ভবত অবশ্য আসলে সত্যিই"
    };

    private static final String TYPO_TEXT =
        "teh=the hte=the thier=their taht=that thsi=this adn=and nad=and wiht=with waht=what jsut=just knwo=know abotu=about yuo=you recieve=receive recieved=received definately=definitely definatly=definitely seperate=separate occured=occurred occurence=occurrence becuase=because becasue=because beacuse=because bcause=because wich=which whcih=which freind=friend frend=friend wierd=weird tomorow=tomorrow tommorow=tomorrow tommorrow=tomorrow untill=until alot=a_lot goverment=government enviroment=environment acheive=achieve beleive=believe calender=calendar comming=coming diffrent=different writting=writing begining=beginning dont=don't cant=can't wont=won't isnt=isn't arent=aren't doesnt=doesn't didnt=didn't wasnt=wasn't werent=weren't hasnt=hasn't havent=haven't couldnt=couldn't shouldnt=shouldn't wouldnt=wouldn't im=I'm ive=I've youre=you're theyre=they're thats=that's whats=what's hellow=hello helo=hello thankyou=thank_you thanx=thanks i=I adress=address accomodate=accommodate necesary=necessary neccessary=necessary occassion=occasion succesful=successful sucessful=successful tounge=tongue truely=truly wether=whether whereever=wherever wensday=Wednesday thurday=Thursday beautifull=beautiful interesing=interesting importent=important imortant=important";

    private static final String[] EN = join(EN_CHUNKS);
    private static final String[] BL = join(BL_CHUNKS);
    private static final String[] BN = join(BN_CHUNKS);
    private static final HashMap<String, String> TYPO = new HashMap<String, String>();
    private static final HashSet<String> KNOWN = new HashSet<String>();
    private static final HashSet<String> BN_SET = new HashSet<String>();
    private static final HashMap<String, String[]> BIG = new HashMap<String, String[]>();

    private static final String[] DEF_EN_START = {"I", "The", "ami", "Hello", "What"};
    private static final String[] DEF_EN_MID = {"the", "to", "ami", "and", "I"};
    private static final String[] DEF_BN_START = {"আমি", "আপনি", "কেমন", "তুমি"};
    private static final String[] DEF_BN_MID = {"না", "আমি", "এবং", "কী"};
    private static final String[] DEF_EN_WEAK = {"the", "and", "to", "I", "a"};
    private static final String[] DEF_BN_WEAK = {"আমি", "আপনি", "কেমন", "না", "এবং"};

    // পরের শব্দের অনুমান: "শব্দ:অনুমান১,অনুমান২,অনুমান৩"
    private static final String BIG_TEXT =
        "i:am,have,will you:are,can,have we:are,can,will they:are,have,will he:is,was,has she:is,was,has it:is,was,will "
        + "how:are,to,much what:is,are,do where:are,is,do when:are,will,is why:are,is,do who:is,are,was "
        + "the:best,same,first a:lot,few,good an:hour,idea,old my:name,friend,life your:name,friend,time our:team,friend,family "
        + "this:is,time,one that:is,was,will there:is,are,was here:is,are,you please:send,help,let thank:you thanks:for,a,so "
        + "good:morning,night,luck happy:birthday,new,to see:you,me,the love:you,it,to let:me,us,it can:you,i,we could:you,i,we "
        + "will:be,you,not would:you,like,be do:you,not,it does:it,he,she did:you,he,it are:you,we,they is:it,this,there "
        + "was:a,it,the have:a,to,been has:been,a,the had:a,been,to going:to,home,out want:to,a,you need:to,a,help like:to,it,you "
        + "to:be,the,do of:the,a,course in:the,a,my on:the,my,a for:you,the,me with:you,the,me at:the,home,least "
        + "and:the,i,you but:i,it,the so:much,i,you if:you,i,it not:a,sure,going no:problem,one,way yes:i,please,of ok:thanks,i,sure "
        + "hello:there,sir,everyone hi:there,how,sir dear:sir,friend,all best:wishes,regards,of take:care,a,it nice:to,day,one "
        + "ami:tomake,tomar,ekhon tumi:kemon,ki,amar tui:kemon,ki,kothay apni:kemon,ki,kothay ki:korcho,hoyeche,kore "
        + "kemon:acho,achen,ache kothay:acho,achen,jachho keno:korcho,hoyeche,bolcho ekhon:ki,ami,tumi amar:nam,kache,jonno "
        + "tomar:nam,kache,jonno tomake:bhalobashi,miss,dekhte bhalo:achi,acho,lagche ar:ki,kichu,ekta ekta:kotha,kaj,jinis "
        + "na:hole,bole,thik hae:ami,thik,accha accha:thik,ami,tahole thik:ache,achi,hobe ei:je,ta,kotha tai:ami,tumi,ki "
        + "kintu:ami,tumi,ekhon kobe:asbe,hobe,jabe kokhon:asbe,hobe,jabe sob:thik,bhalo,kichu kichu:na,bolo,ekta "
        + "onek:bhalo,khushi,din dhonnobad:apnake,tomake,sobaike assalamualaikum:bhai,apu,vaiya "
        + "আমি:তোমাকে,এখন,একটু তুমি:কেমন,কী,আমার আপনি:কেমন,কী,আমার কেমন:আছো,আছেন,লাগছে কী:করছো,করছেন,হয়েছে "
        + "কি:করছো,করছেন,হয়েছে আমার:নাম,কাছে,জন্য তোমার:নাম,কাছে,জন্য ভালো:আছি,আছো,লাগছে শুভ:সকাল,রাত্রি,জন্মদিন "
        + "ধন্যবাদ:আপনাকে,তোমাকে,সবাইকে আজ:আমি,কী,সকালে এখন:কী,আমি,তুমি আর:কী,কিছু,একটু না:আমি,তুমি,এটা "
        + "হ্যাঁ:আমি,ঠিক,আচ্ছা আচ্ছা:ঠিক,আমি,তাহলে ঠিক:আছে,আছি,হবে তাহলে:আমি,তুমি,কী";

    static {
        for (int i = 0; i < BN.length; i++) {
            BN_SET.add(BN[i]);
        }
        String[] bp = BIG_TEXT.split(" ");
        for (int i = 0; i < bp.length; i++) {
            int c = bp[i].indexOf(':');
            if (c > 0) {
                BIG.put(bp[i].substring(0, c), bp[i].substring(c + 1).split(","));
            }
        }
        for (int i = 0; i < EN.length; i++) {
            KNOWN.add(EN[i]);
        }
        for (int i = 0; i < BL.length; i++) {
            KNOWN.add(BL[i]);
        }
        String[] p = TYPO_TEXT.split(" ");
        for (int i = 0; i < p.length; i++) {
            int eq = p[i].indexOf('=');
            if (eq > 0) {
                TYPO.put(p[i].substring(0, eq), p[i].substring(eq + 1).replace('_', ' '));
            }
        }
    }

    private static String[] join(String[] chunks) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(chunks[i]);
        }
        return sb.toString().split(" ");
    }

    /** টাইপ করা শব্দ w এর জন্য সর্বোচ্চ ৩টি সাজেশন। */
    public static String[] suggest(String w, boolean bangla, boolean autoOn) {
        ArrayList<String> out = new ArrayList<String>();
        if (w == null || w.length() == 0) {
            return new String[0];
        }
        if (bangla) {
            for (int i = 0; i < BN.length && out.size() < 3; i++) {
                String s = BN[i];
                if (s.length() > w.length() && s.startsWith(w) && !out.contains(s)) {
                    out.add(s);
                }
            }
            return out.toArray(new String[0]);
        }

        String lw = w.toLowerCase();
        if (autoOn) {
            String fx = TYPO.get(lw);
            if (fx != null && !fx.equalsIgnoreCase(w)) {
                out.add(fx);
            }
        }

        ArrayList<String> en = prefix(EN, lw, 3);
        ArrayList<String> bl = prefix(BL, lw, 3);
        int ei = 0;
        int bi = 0;
        while (out.size() < 3 && (ei < en.size() || bi < bl.size())) {
            if (ei < en.size()) {
                addUnique(out, en.get(ei++));
            }
            if (out.size() < 3 && bi < bl.size()) {
                addUnique(out, bl.get(bi++));
            }
        }

        if (out.isEmpty() && lw.length() >= 3 && !KNOWN.contains(lw)) {
            for (int i = 0; i < EN.length && out.size() < 3; i++) {
                if (near(lw, EN[i])) {
                    addUnique(out, EN[i]);
                }
            }
            for (int i = 0; i < BL.length && out.size() < 3; i++) {
                if (near(lw, BL[i])) {
                    addUnique(out, BL[i]);
                }
            }
        }

        String[] res = new String[out.size()];
        for (int i = 0; i < res.length; i++) {
            res[i] = applyCase(w, out.get(i));
        }
        return res;
    }

    /** নিশ্চিত ভুল বানান হলে ঠিক শব্দ, নইলে null। */
    public static String autoCorrect(String w) {
        if (w == null || w.length() == 0) {
            return null;
        }
        String fx = TYPO.get(w.toLowerCase());
        if (fx == null) {
            return null;
        }
        String r = applyCase(w, fx);
        return r.equals(w) ? null : r;
    }

    /** শব্দটা তালিকায় আছে কিনা (ইংরেজি/Banglish হলে বড়-ছোট হাতের অক্ষর ধরা হয় না)। */
    public static boolean isKnown(String w, boolean bangla) {
        if (w == null || w.length() == 0) {
            return false;
        }
        if (bangla) {
            return BN_SET.contains(w);
        }
        String lw = w.toLowerCase();
        return KNOWN.contains(lw) && !TYPO.containsKey(lw) || lw.equals("i");
    }

    /**
     * টাইপ করা শব্দের জন্য দুই দল সাজেশন: [0] = জোরালো (বানান/শুরুর অক্ষর মেলে), [1] = দুর্বল (এলোমেলো শব্দের জন্য)।
     * দুই দল মিলিয়ে সবসময় কমপক্ষে ৩টি পাওয়া যায়।
     */
    public static String[][] candidates(String w, boolean bangla, boolean autoOn) {
        String lw = bangla ? w : w.toLowerCase();
        ArrayList<String> strong = new ArrayList<String>();
        ArrayList<String> weak = new ArrayList<String>();
        ArrayList<String> pre = new ArrayList<String>();
        ArrayList<String> e1 = new ArrayList<String>();
        ArrayList<String> e2 = new ArrayList<String>();
        ArrayList<String> fl = new ArrayList<String>();

        if (!bangla && autoOn) {
            String fx = TYPO.get(lw);
            if (fx != null && !fx.equalsIgnoreCase(w)) {
                strong.add(fx);
            }
        }
        if (bangla) {
            scan(BN, lw, pre, e1, e2, fl);
        } else {
            ArrayList<String> pe = new ArrayList<String>();
            ArrayList<String> pb = new ArrayList<String>();
            ArrayList<String> e1e = new ArrayList<String>();
            ArrayList<String> e1b = new ArrayList<String>();
            ArrayList<String> e2e = new ArrayList<String>();
            ArrayList<String> e2b = new ArrayList<String>();
            ArrayList<String> fle = new ArrayList<String>();
            ArrayList<String> flb = new ArrayList<String>();
            scan(EN, lw, pe, e1e, e2e, fle);
            scan(BL, lw, pb, e1b, e2b, flb);
            mix(pre, pe, pb);
            mix(e1, e1e, e1b);
            mix(e2, e2e, e2b);
            mix(fl, fle, flb);
        }
        for (int i = 0; i < pre.size(); i++) {
            addTo(strong, pre.get(i), lw);
        }
        for (int i = 0; i < e1.size(); i++) {
            addTo(strong, e1.get(i), lw);
        }
        for (int i = 0; i < e2.size(); i++) {
            addTo(strong, e2.get(i), lw);
        }
        String[] def = bangla ? DEF_BN_WEAK : DEF_EN_WEAK;
        for (int i = 0; i < fl.size(); i++) {
            if (!strong.contains(fl.get(i))) {
                addTo(weak, fl.get(i), lw);
            }
        }
        for (int i = 0; i < def.length; i++) {
            if (!strong.contains(def[i])) {
                addTo(weak, def[i], lw);
            }
        }
        String[][] res = new String[2][];
        res[0] = caseAll(w, strong, bangla);
        res[1] = caseAll(w, weak, bangla);
        return res;
    }

    /** স্পেসের পরের শব্দের অনুমান: সবসময় ৩টি। [0] = সবচেয়ে সম্ভাব্য। */
    public static String[] next(String prev, boolean bangla, boolean start) {
        ArrayList<String> r = new ArrayList<String>();
        if (prev != null && prev.length() > 0 && !start) {
            String[] b = BIG.get(bangla ? prev : prev.toLowerCase());
            if (b != null) {
                for (int i = 0; i < b.length; i++) {
                    addTo(r, b[i], "");
                }
            }
        }
        String[] def = bangla ? (start ? DEF_BN_START : DEF_BN_MID) : (start ? DEF_EN_START : DEF_EN_MID);
        for (int i = 0; i < def.length; i++) {
            addTo(r, def[i], "");
        }
        String[] res = new String[3];
        for (int i = 0; i < 3; i++) {
            String x = i < r.size() ? r.get(i) : "";
            if (start && !bangla && x.length() > 0) {
                x = Character.toUpperCase(x.charAt(0)) + x.substring(1);
            }
            res[i] = x;
        }
        return res;
    }

    private static void scan(String[] list, String lw, ArrayList<String> pre, ArrayList<String> e1,
                             ArrayList<String> e2, ArrayList<String> fl) {
        for (int i = 0; i < list.length; i++) {
            String s = list[i];
            if (s.length() == 0 || s.equals(lw)) {
                continue;
            }
            if (s.length() > lw.length() && s.startsWith(lw)) {
                if (pre.size() < 6) {
                    pre.add(s);
                }
                continue;
            }
            if (lw.length() >= 3) {
                int d = lev(lw, s, 2);
                if (d == 1 && e1.size() < 6) {
                    e1.add(s);
                    continue;
                }
                if (d == 2 && lw.length() >= 4 && e2.size() < 6) {
                    e2.add(s);
                    continue;
                }
            }
            if (fl.size() < 6 && s.charAt(0) == lw.charAt(0)) {
                fl.add(s);
            }
        }
    }

    private static void mix(ArrayList<String> out, ArrayList<String> a, ArrayList<String> b) {
        int n = Math.max(a.size(), b.size());
        for (int i = 0; i < n; i++) {
            if (i < a.size()) {
                out.add(a.get(i));
            }
            if (i < b.size()) {
                out.add(b.get(i));
            }
        }
    }

    private static void addTo(ArrayList<String> out, String s, String exclude) {
        if (out.size() < 3 && s.length() > 0 && !s.equalsIgnoreCase(exclude) && !out.contains(s)) {
            out.add(s);
        }
    }

    private static String[] caseAll(String typed, ArrayList<String> list, boolean bangla) {
        String[] r = new String[list.size()];
        for (int i = 0; i < r.length; i++) {
            r[i] = bangla ? list.get(i) : applyCase(typed, list.get(i));
        }
        return r;
    }

    private static int lev(String a, String b, int max) {
        int la = a.length();
        int lb = b.length();
        if (Math.abs(la - lb) > max) {
            return max + 1;
        }
        int[] prev = new int[lb + 1];
        int[] cur = new int[lb + 1];
        for (int j = 0; j <= lb; j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= la; i++) {
            cur[0] = i;
            int best = cur[0];
            for (int j = 1; j <= lb; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
                cur[j] = v;
                if (v < best) {
                    best = v;
                }
            }
            if (best > max) {
                return max + 1;
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[lb];
    }

    private static ArrayList<String> prefix(String[] list, String lw, int max) {
        ArrayList<String> r = new ArrayList<String>();
        for (int i = 0; i < list.length && r.size() < max; i++) {
            String s = list[i];
            if (s.length() > lw.length() && s.startsWith(lw)) {
                r.add(s);
            }
        }
        return r;
    }

    private static void addUnique(ArrayList<String> out, String s) {
        if (!out.contains(s) && out.size() < 3) {
            out.add(s);
        }
    }

    private static String applyCase(String typed, String word) {
        if (typed.length() > 1 && typed.equals(typed.toUpperCase()) && !typed.equals(typed.toLowerCase())) {
            return word.toUpperCase();
        }
        if (Character.isUpperCase(typed.charAt(0)) && word.length() > 0) {
            return Character.toUpperCase(word.charAt(0)) + word.substring(1);
        }
        return word;
    }

    /** a ও b এর মধ্যে একটি অক্ষরের তফাত (বদল, বাদ, বাড়তি, বা পাশাপাশি অদলবদল) হলে true। */
    private static boolean near(String a, String b) {
        int la = a.length();
        int lb = b.length();
        if (a.equals(b) || Math.abs(la - lb) > 1) {
            return false;
        }
        if (la == lb) {
            int diff = 0;
            int first = -1;
            for (int i = 0; i < la; i++) {
                if (a.charAt(i) != b.charAt(i)) {
                    diff++;
                    if (first < 0) {
                        first = i;
                    }
                }
            }
            if (diff == 1) {
                return true;
            }
            if (diff == 2 && first + 1 < la && a.charAt(first) == b.charAt(first + 1)
                    && a.charAt(first + 1) == b.charAt(first)) {
                return true;
            }
            return false;
        }
        String s = la < lb ? a : b;
        String l = la < lb ? b : a;
        int i = 0;
        while (i < s.length() && s.charAt(i) == l.charAt(i)) {
            i++;
        }
        return s.substring(i).equals(l.substring(i + 1));
    }
}

# Open-Jarvis kivabe run korbe (Roman Bangla guide)

## Ja ja lagbe
- Ekta computer (Windows / Mac / Linux)
- Android Studio (free, developer.android.com theke download)
- Internet (prothombar Gradle ar library download hobe)
- Gemini API key (Google AI Studio theke free banano jay)
- Chaile nijer Android phone, na hole emulator

## Step 1: Project download
Option A (Git thakle):
```bash
git clone https://github.com/mdfoysalkabir19999/Open-Jarvis.git
```

Option B (Git na thakle):
GitHub repo page e giye green **Code** button > **Download ZIP**, tarpor unzip koro.

## Step 2: Android Studio te kholo
1. Android Studio kholo.
2. **Open** chap diye Open-Jarvis folder ta select koro.
3. Prothombar **Gradle sync** hobe. Internet on rakho, koyek minute lagte pare.
4. Jodi Gradle wrapper niye kichu chaay, Android Studio ke generate korte dao.
5. Niche **Build** tab e error dekhle screenshot rekhe dao.

## Step 3: Phone e run
1. Phone e **Settings > About phone** e giye **Build number** e 7 bar tap kore Developer options on koro.
2. **Developer options** theke **USB debugging** on koro.
3. USB cable diye phone computer e lagao, phone e permission chaile Allow dao.
4. Android Studio er upore device list e phone er naam ashle select koro.
5. Green **Run** (play) button chap dao. App phone e install hoye khulbe.

Phone na thakle: Android Studio te **Device Manager** theke ekta emulator baniye run koro. Voice input emulator e nao kaj korte pare, phone ei bhalo.

## Step 4: API key boshao
1. Google AI Studio (aistudio.google.com) te giye **Create API key** diye key banao.
2. App khulle Settings section dekhabe. **Gemini API key** ghore key boshao.
3. Model default `gemini-flash-latest` thakuk.
4. **Save settings** chap dao.

**Key kauke pathabe na, GitHub e tulbe na.** Key shudhu phone ei save thake.

## Step 5: Test checklist
- [ ] Chat e likho: "tumi ke?" — AI reply ashe kina
- [ ] Roman Bangla te likho — reply Roman Bangla te ashe kina
- [ ] Voice button chepe Bangla bolo — lekha box e boshe kina
- [ ] Spoken reply on rekhe message pathao — mukhe bole kina
- [ ] "10 minute por mone koriye dio pani khete" — confirmation + notification ashe kina (test er jonno "1 minute por" bolo)
- [ ] "note rakho: test note" tarpor "note gula dekhao"
- [ ] "todo add koro bazar kora" tarpor "todo list dekhao"
- [ ] "trade log koro BTCUSD long entry 48415 sl 47300 tp 48800 lot 0.01 risk 100" tarpor "journal dekhao"
- [ ] App bondho kore abar kholo — history thake kina

## Common problem
- **Gradle sync fail:** internet check koro, Android Studio update koro, tarpor **File > Sync Project with Gradle Files**.
- **AI reply ashe na:** API key thik ache kina, internet ache kina, model naam `gemini-flash-latest` ache kina dekho.
- **Voice kaj kore na:** phone e Google speech service / Google app enable ache kina dekho.
- **Bangla voice ulta-palta shonay:** phone Settings > Text-to-speech theke Bangla voice download koro.
- **Notification ashe na:** app er notification permission Allow korecho kina dekho.

## Error hole
Build tab er error ba app er screenshot pathao. Kon step e atkecho setao bolo.

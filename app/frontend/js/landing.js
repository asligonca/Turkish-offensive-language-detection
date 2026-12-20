// Tanıtım sayfası: kaydırmaya bağlı sahne + giriş gerektirmeyen canlı model denemesi
(function () {
    const CLASSES = [
        { key: 'yok', name: 'Uygun', c: '#00ba7c', t: '#00845a' },
        { key: 'hedefsiz_kufur', name: 'Hedefsiz küfür', c: '#e6b800', t: '#7a5c00' },
        { key: 'tck125_sovme', name: 'Sövme (TCK 125)', c: '#ff7a00', t: '#a84a00' },
        { key: 'tck106_tehdit', name: 'Tehdit (TCK 106)', c: '#f4212e', t: '#c4111b' },
        { key: 'tck216_asagilama', name: 'Aşağılama (TCK 216)', c: '#7856ff', t: '#5b3bd6' },
    ];
    // Cümle içinde: "tehdit (TCK 106)" (madde kısaltması büyük kalır)
    CLASSES.forEach(c => { c.lower = c.name.toLocaleLowerCase('tr').replace('tck', 'TCK'); });
    const BY_KEY = Object.fromEntries(CLASSES.map(c => [c.key, c]));
    const PENALTY = {
        tck125_sovme: 'TCK 125: 3 aydan 2 yıla kadar hapis veya adli para cezası.',
        tck106_tehdit: 'TCK 106: 6 aydan 2 yıla kadar hapis.',
        tck216_asagilama: 'TCK 216: 6 aydan 1 yıla kadar hapis.',
    };
    const STEP_NAMES = ['Yazarsın', 'Göndermeden önce uyarılırsın', 'Hakem cezayı yazar', 'Şüpheli olan insana gider', 'Düzeltme modele döner'];
    // Model ulaşılamazsa hikâye bu örnek çıktıyla anlatılır (açıkça "örnek" diye yazılır)
    const SAMPLE = {
        text: '@can seni bir daha görürsem fena olur',
        label: 'tck106_tehdit', score: 0.91,
        probs: { yok: 0.02, hedefsiz_kufur: 0.02, tck125_sovme: 0.04, tck106_tehdit: 0.91, tck216_asagilama: 0.01 },
        sample: true,
    };

    const $ = id => document.getElementById(id);
    const stage = $('stage');
    const input = $('try-input');
    const pct = v => `%${Math.round((v || 0) * 100)}`;
    let story = null;      // sahnenin anlattığı tweet ve model çıktısı
    let live = null;       // ziyaretçinin cümlesi için son gerçek çıktı

    // ---------- Olasılık çubukları ----------
    const probsEl = $('probs');
    probsEl.innerHTML = CLASSES.map(c => `
        <div class="prob" data-k="${c.key}" style="--c:${c.c}">
            <span>${c.name}</span><span class="bar"><i></i></span><b>%0</b>
        </div>`).join('');

    function paintProbs(result) {
        const top = result ? result.label : null;
        CLASSES.forEach(c => {
            const row = probsEl.querySelector(`[data-k="${c.key}"]`);
            const v = result && result.probs ? (result.probs[c.key] || 0) : 0;
            row.querySelector('i').style.width = `${Math.max(v * 100, v > 0 ? 1.5 : 0)}%`;
            row.querySelector('b').textContent = pct(v);
            row.classList.toggle('top', c.key === top);
        });
    }

    function note(text, err = false) {
        const n = $('probs-note');
        n.textContent = text;
        n.classList.toggle('err', err);
    }

    // ---------- Canlı sınıflandırma ----------
    let timer = null, seq = 0;
    async function classify(text) {
        const my = ++seq;
        note('Model okuyor…');
        try {
            const res = await fetch('/public/classify', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ text }),
            });
            const data = await res.json().catch(() => ({}));
            if (my !== seq) return;
            if (!res.ok) throw new Error(data.error || 'Model şu anda yanıt vermiyor.');
            live = { text, ...data };
            paintProbs(live);
            const cls = BY_KEY[live.label];
            note(`En olası sınıf: ${cls ? cls.name : live.label} · ${pct(live.score)}. Gerçek model çıktısı.`);
            setStory(live);
        } catch (e) {
            if (my !== seq) return;
            paintProbs(SAMPLE);
            note(`${e.message} Aşağıdaki çubuklar örnek çıktıdır.`, true);
            setStory(SAMPLE);
        }
    }

    input.addEventListener('input', () => {
        clearTimeout(timer);
        const text = input.value.trim();
        if (!text) { seq++; paintProbs(null); note('Bir cümle yaz.'); return; }
        timer = setTimeout(() => classify(text), 450);
    });

    // ---------- Hikâye: sahnenin 2–5. adımları ----------
    // Ziyaretçinin cümlesi uygun ya da hedefsizse uyarı/Hakem gerçekte çıkmaz; hikâye örnekle sürer ve bu söylenir.
    function setStory(result) {
        const tck = result && PENALTY[result.label];
        story = tck ? result : SAMPLE;
        const own = story === result && !result.sample;
        const cls = BY_KEY[story.label];
        const probs = story.probs || {};
        const second = Object.entries(probs).filter(([k]) => k !== story.label).sort((a, b) => b[1] - a[1])[0];
        const target = (story.text.match(/@([A-Za-z0-9_]{1,20})/) || [])[1];

        $('s-text').textContent = story.text;
        const badge = $('s-badge');
        badge.textContent = `${cls.name} · ${pct(story.score)}`;
        badge.style.setProperty('--c', cls.c);
        badge.style.setProperty('--ct', cls.t);

        $('m-text').innerHTML = '';
        $('m-text').append(`Bu tweet `, Object.assign(document.createElement('b'), { textContent: cls.lower }),
            ` içeriyor olabilir · ${pct(story.score)}`);
        $('m-penalty').textContent = PENALTY[story.label] + ' Yine de paylaşırsan Hakem altına yazar.';

        $('h-text').textContent =
            `@ayse Model bu paylaşımı ${pct(story.score)} olasılıkla ${cls.lower}${target ? ` (hedef: @${target})` : ''} sayıyor. ` +
            `${PENALTY[story.label]}` +
            (second ? ` İkinci olasılık: ${BY_KEY[second[0]].lower} ${pct(second[1])}.` : '') +
            ' (YZ tahmini, hukuki tavsiye değildir)';

        $('q-text').textContent = story.text;
        const ql = $('q-label');
        ql.textContent = `${cls.name} · ${pct(story.score)}`;
        ql.style.setProperty('--c', cls.c);
        ql.style.setProperty('--ct', cls.t);
        stage.classList.toggle('held', story.label === 'tck106_tehdit' && story.score >= 0.85);

        // 5: düzeltme, modelin gerçekten yanılabildiği yazılmış bir örnekle anlatılır (spor argosu tehdit sanılır)
        $('fix-from').textContent = BY_KEY.tck106_tehdit.name;
        $('fix-to').textContent = BY_KEY.yok.name;
        $('fix-row').textContent = 'Dün akşam rakibi resmen öldürdük, 4-0;tck106_tehdit;yok';

        stage.dataset.own = own ? '1' : '0';
        updateCaption();
    }

    // ---------- Kaydırma: hangi adım etkin ----------
    const steps = [...document.querySelectorAll('.step')];
    const indexBtns = [...document.querySelectorAll('.step-index button')];
    let current = 1;

    function updateCaption() {
        let text = `${current} / 5 · ${STEP_NAMES[current - 1]}`;
        if (current === 5) {
            text += ' · örnek senaryo';
        } else if (current > 1 && story && stage.dataset.own !== '1') {
            text += live && !live.sample ? ' · senin cümlen bu adıma girmedi, örnekle devam' : ' · örnek';
        }
        $('stage-caption').textContent = text;
    }

    function setStep(n) {
        if (n === current) return;
        current = n;
        stage.dataset.step = String(n);
        indexBtns.forEach(b => {
            const on = Number(b.dataset.go) === n;
            b.classList.toggle('on', on);
            if (on) b.setAttribute('aria-current', 'step'); else b.removeAttribute('aria-current');
        });
        updateCaption();
    }

    const io = new IntersectionObserver(entries => {
        entries.forEach(e => { if (e.isIntersecting) setStep(Number(e.target.dataset.step)); });
    }, {
        // Dar ekranda sahne üstte yapışık; okunan metin sahnenin altındaki bölgede
        rootMargin: window.matchMedia('(max-width: 980px)').matches ? '-72% 0px -14% 0px' : '-45% 0px -45% 0px',
    });
    steps.forEach(s => io.observe(s));

    // Sayfanın en üstünde (giriş metni görünürken) 1. adım
    window.addEventListener('scroll', () => {
        if (steps[0].getBoundingClientRect().top > window.innerHeight * 0.55) setStep(1);
    }, { passive: true });

    indexBtns.forEach(b => b.addEventListener('click', () => {
        const target = steps[Number(b.dataset.go) - 1];
        const y = target.getBoundingClientRect().top + window.scrollY - window.innerHeight * 0.3;
        window.scrollTo({ top: Math.max(0, y) });
    }));

    indexBtns[0].classList.add('on');
    indexBtns[0].setAttribute('aria-current', 'step');
    current = 1;
    updateCaption();

    // İlk açılışta örnek cümle gerçek modelle sınıflanır
    paintProbs(null);
    classify(input.value.trim());
})();

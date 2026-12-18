// Ziyaretcinin sistemine uygun dosyayi ustteki dugmeye koyar. Telefonda ve taninmayan sistemde dugme indirme bolumune goturur.
// Tarayici Mac'in islemcisini soylemez; bu yuzden Mac'te iki secenek gosterilir.
const sistem = navigator.userAgent;
const onerilen = document.getElementById('onerilen');
if (/Windows NT/.test(sistem)) {
  const asil = document.querySelector('a[href$="windows.exe"]');
  onerilen.href = asil.href;
  onerilen.download = '';
  onerilen.innerHTML = '<span>Windows için indir</span> ' + asil.querySelector('.boyut').outerHTML;
  document.getElementById('diger').hidden = false;
} else if (/Macintosh/.test(sistem) && navigator.maxTouchPoints < 2) {      // iPad kendini Macintosh diye tanitir
  onerilen.textContent = 'Mac için indir';
}

// Baslikta suzulen sehir: hareket istemeyen ziyaretcide durgun baslar, herkes durdurabilir.
const dongu = document.querySelector('.giris-video');
const donguDugme = document.querySelector('.dongu-dugme');
function donguyuAyarla(dursun) {
  if (dursun) { dongu.pause(); } else { dongu.play().catch(() => {}); }
  donguDugme.textContent = dursun ? 'Arka planı oynat' : 'Arka planı durdur';
}
donguDugme.addEventListener('click', () => donguyuAyarla(!dongu.paused));
if (matchMedia('(prefers-reduced-motion: reduce)').matches) {
  dongu.removeAttribute('autoplay');
  donguyuAyarla(true);
}

// Galeri: kucuk resme basinca buyugu ve aciklamasi degisir.
const video = document.getElementById('vitrin-video');
const resim = document.getElementById('vitrin-resim');
const kucukler = document.querySelectorAll('.kucuk');
kucukler.forEach(k => k.addEventListener('click', () => {
  const videoMu = k.classList.contains('kucuk-video');
  video.hidden = !videoMu;
  resim.hidden = videoMu;
  if (videoMu) {
    video.play();
  } else {
    video.pause();
    resim.src = k.firstElementChild.src;
    resim.alt = k.firstElementChild.alt;
  }
  document.getElementById('vitrin-yazi').textContent = k.dataset.yazi;
  kucukler.forEach(d => d.removeAttribute('aria-current'));
  k.setAttribute('aria-current', 'true');
}));

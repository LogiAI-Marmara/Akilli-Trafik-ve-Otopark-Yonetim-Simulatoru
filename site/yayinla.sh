#!/bin/bash
# Siteyi ve kurulum dosyalarini https://trafik.shikilabs.io adresine koyar (Git Bash ya da Linux'ta calisir).
# Once paketler uretilmis olmali: kod push'laninca kendiliginden, ya da "gh workflow run paketler.yml --ref yeni-ozellikler".
# Kullanim: site/yayinla.sh [calisma-no]     (numara verilmezse son basarili calismanin paketleri)
#           site/yayinla.sh --yalniz-site     (paketler ayni kalir)
set -euo pipefail
cd "$(dirname "$0")"
SUNUCU=ubuntu@129.152.14.155
ANAHTAR="${TRAFIK_ANAHTAR:-$HOME/.ssh/docdrift_oracle}"
HEDEF=/srv/akilli-trafik/web
PAKETLER="AkilliTrafik-windows.exe AkilliTrafik-mac-apple-silicon.dmg AkilliTrafik-mac-intel.dmg AkilliTrafik-linux.deb AkilliTrafik-linux.rpm"
uzakta() { ssh -i "$ANAHTAR" -o BatchMode=yes "$SUNUCU" "$@"; }

gecici=$(mktemp -d); trap 'rm -rf "$gecici"' EXIT
mkdir "$gecici/site"
cp -r index.html stil.css sayfa.js font medya "$gecici/site/"
cp ../paketleme/simge.svg "$gecici/site/"

if [ "${1:-}" = --yalniz-site ]; then
    boyutlar=$(uzakta "cd $HEDEF/indir && stat -c '%n %s' $PAKETLER")
else
    no=${1:-$(gh run list --workflow paketler.yml --status success -L 1 --json databaseId -q '.[0].databaseId')}
    [ -n "$no" ] || { echo "Basarili paketleme calismasi yok."; exit 1; }
    echo "Paketler: calisma $no"
    gh run download "$no" -p 'paket-*' -D "$gecici/paketler"
    mkdir "$gecici/site/indir"
    mv "$gecici"/paketler/*/* "$gecici/site/indir/"
    boyutlar=$(cd "$gecici/site/indir" && stat -c '%n %s' $PAKETLER)     # biri eksikse burada durur
fi

# sayfadaki {{dosya}} yerlerine boyutlari yazar
while read -r ad bayt; do
    mb=$(awk -v b="$bayt" 'BEGIN { printf "%.1f", b / 1048576 }' | tr . ,)
    sed -i "s/{{$ad}}/$mb MB/" "$gecici/site/index.html"
done <<< "$boyutlar"
if grep -n '{{' "$gecici/site/index.html"; then echo "Doldurulmamis boyut var."; exit 1; fi

# once yan klasore yuklenir, sonra yer degistirir: ziyaretci yarim dosya indirmez
uzakta "rm -rf $HEDEF.yeni && mkdir $HEDEF.yeni"
tar -C "$gecici/site" -cf - . | uzakta "tar -C $HEDEF.yeni -xf - && chmod -R a+rX $HEDEF.yeni
    if [ ! -d $HEDEF.yeni/indir ]; then cp -al $HEDEF/indir $HEDEF.yeni/indir; fi
    rm -rf $HEDEF.eski; if [ -d $HEDEF ]; then mv $HEDEF $HEDEF.eski; fi
    mv $HEDEF.yeni $HEDEF && rm -rf $HEDEF.eski"

# disaridan denetim: her dosyanin boyutu yuklenenle ayni mi?
while read -r ad bayt; do
    gelen=$(curl -fsSI "https://trafik.shikilabs.io/indir/$ad" | tr -d '\r' | awk 'tolower($1) == "content-length:" { print $2 }')
    [ "$gelen" = "$bayt" ] || { echo "BOYUT FARKLI: $ad sunucu=$gelen beklenen=$bayt"; exit 1; }
    echo "tamam $ad $bayt"
done <<< "$boyutlar"

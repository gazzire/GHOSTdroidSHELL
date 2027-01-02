# Gera build/GHOSTdroidSHELL.apk sem Gradle. Precisa do JDK 17 e do SDK do Android
# (platform 34 e build-tools), em ANDROID_HOME ou na pasta ferramentas/.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Ver-Erro { if ($LASTEXITCODE -ne 0) { throw "Falhou (codigo $LASTEXITCODE)" } }

$windows = $env:OS -eq 'Windows_NT'
$exe = ''; $bat = ''
if ($windows) { $exe = '.exe'; $bat = '.bat' }
$sdk = 'ferramentas'
if ($env:ANDROID_HOME -and -not (Test-Path $sdk)) { $sdk = $env:ANDROID_HOME }

$aapt2 = Get-ChildItem $sdk -Recurse -Filter "aapt2$exe" -ErrorAction SilentlyContinue | Sort-Object FullName | Select-Object -Last 1
$jar = Get-ChildItem $sdk -Recurse -Filter android.jar -ErrorAction SilentlyContinue | Where-Object { $_.Directory.Name -eq 'android-34' } | Select-Object -First 1
if (-not $aapt2 -or -not $jar) { throw 'Faltam build-tools e platform android-34 (veja o README).' }
$bt = $aapt2.DirectoryName

Remove-Item build -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory build/classes, build/dex, build/teste | Out-Null

javac -d build/teste src/br/ghost/shell/Politica.java src/br/ghost/shell/Repeticao.java teste/PoliticaTeste.java teste/RepeticaoTeste.java; Ver-Erro
java -cp build/teste PoliticaTeste; Ver-Erro
java -cp build/teste RepeticaoTeste; Ver-Erro
javac -encoding utf8 -d build/gemini src/br/ghost/shell/TradutorGemini.java teste/TradutorGeminiTeste.java (Get-ChildItem teste/stub -Recurse -Filter *.java).FullName; Ver-Erro
java -cp build/gemini TradutorGeminiTeste; Ver-Erro

# Numero da versao: o da compilacao no GitHub, para o Android aceitar como atualizacao.
$numero = 1
if ($env:GITHUB_RUN_NUMBER) { $numero = $env:GITHUB_RUN_NUMBER }
& $aapt2.FullName compile --dir res -o build/res.zip; Ver-Erro
& $aapt2.FullName link -I $jar.FullName --manifest AndroidManifest.xml --min-sdk-version 28 --target-sdk-version 34 --version-code $numero --version-name "0.1.$numero" -o build/base.apk build/res.zip; Ver-Erro
javac --release 8 -encoding utf8 -classpath $jar.FullName -d build/classes (Get-ChildItem src -Recurse -Filter *.java).FullName; Ver-Erro
& "$bt/d8$bat" --min-api 28 --lib $jar.FullName --output build/dex (Get-ChildItem build/classes -Recurse -Filter *.class).FullName; Ver-Erro
jar uf build/base.apk -C build/dex classes.dex; Ver-Erro
& "$bt/zipalign$exe" -f 4 build/base.apk build/alinhado.apk; Ver-Erro

# Chave: a fixa (segredos do GitHub ou pasta do usuario). Sem ela, uma de teste.
# A chave fixa nunca fica no repositorio.
$chave = 'teste.keystore'
$fixa = 'nao'
$pasta = Join-Path $HOME 'chaves/ghostdroid'
if ($env:CHAVE_BASE64 -and $env:CHAVE_SENHA) {
    $chave = 'build/fixa.keystore'
    [IO.File]::WriteAllBytes((Join-Path $PSScriptRoot $chave), [Convert]::FromBase64String($env:CHAVE_BASE64.Trim()))
    $env:SENHA_APK = $env:CHAVE_SENHA.Trim()
    $fixa = 'sim'
} elseif (Test-Path "$pasta/release.keystore") {
    $chave = "$pasta/release.keystore"
    $env:SENHA_APK = (Get-Content "$pasta/senha.txt" -Raw).Trim()
    $fixa = 'sim'
} else {
    $env:SENHA_APK = 'android'
    if (-not (Test-Path $chave)) {
        keytool -genkeypair -keystore $chave -storepass android -keypass android -alias teste -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Teste"; Ver-Erro
    }
}
& "$bt/apksigner$bat" sign --ks $chave --ks-pass env:SENHA_APK --out build/GHOSTdroidSHELL.apk build/alinhado.apk; Ver-Erro
Remove-Item build/fixa.keystore -ErrorAction SilentlyContinue
$env:SENHA_APK = $null
& "$bt/apksigner$bat" verify --print-certs build/GHOSTdroidSHELL.apk; Ver-Erro
if ($env:GITHUB_OUTPUT) { Add-Content $env:GITHUB_OUTPUT "fixa=$fixa" }
Write-Host "Pronto: build/GHOSTdroidSHELL.apk (chave fixa: $fixa)"

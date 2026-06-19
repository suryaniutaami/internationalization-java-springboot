# Regex-Based i18n Converter

Program untuk mendeteksi hardcoded user-facing text pada source code Java Spring Boot menggunakan regular expression, lalu menghasilkan file `messages.properties` dan `messages_{locale}.properties`.


## Modul

- `scanner.ProjectScanner`: memindai semua file `.java` di dalam project target.
- `engine.DetectorEngine`: menjalankan seluruh detector.
- `detector.*`: mendeteksi pola `ResponseEntity`, validation annotation, email subject, concatenation sederhana, dan `String.format`.
- `filter.*`: mengabaikan string teknis seperti endpoint, HTTP header, URL, MIME type, format tanggal, prompt panjang, dan log/debug.
- `generator.KeyGenerator`: membuat key i18n.
- `generator.DuplicateMessageRegistry`: menyimpan peta i18n dan menghindari duplikasi pesan.
- `generator.PropertiesGenerator`: menghasilkan file properties.
- `Main`: menjalankan pipeline lengkap.

## How to Build

```bash
mvn clean package
```

## How to Run

Format:

```bash
java -jar target/i18n-regex-converter-1.0.0.jar <project_path> [output_dir] [locales] [source_locale]
```

Contoh:

```bash
java -jar target/i18n-regex-converter-1.0.0.jar ./examples/sample-project ./output en,id en
```

Atau dengan Maven exec:

```bash
mvn exec:java -Dexec.args="./examples/sample-project ./output en,id en"
```

## Output

Untuk contoh locale `en,id`, program menghasilkan:

- `messages.properties`
- `messages_en.properties`
- `messages_id.properties`

Locale sumber (`en`) akan berisi teks asli. Locale selain sumber diberi prefix `TODO:` untuk dilengkapi secara manual atau menggunakan API.

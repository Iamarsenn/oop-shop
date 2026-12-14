# OOP Shop

An online shopping cart written in Java for the OOP course (section 001) end-term exam.
It runs two ways, both on the same model and service classes:

- **Web shop** (`WebApp.java`): a web page at http://localhost:8080, served by Java's built-in `HttpServer`.
- **Console app** (`Main.java`): a numbered text menu.

The products are the 20 classmates of section 001, $1 each, 3 in stock.

![The record wall](docs/screenshots/wall.jpg)

## Run it

You need IntelliJ IDEA and any JDK 8 or newer. No libraries, no internet.

1. Clone the repository, or download it with **Code → Download ZIP** and unzip it.
2. In IntelliJ choose **File → Open** and select the project folder.
3. If IntelliJ shows *No SDK*, pick a JDK in **File → Project Structure → Project → SDK**.
4. **Web version:** open `src/com/shop/web/WebApp.java`, click the green arrow next to `main`,
   then open http://localhost:8080 in a browser. Stop it with the red Stop button.
5. **Console version:** run `src/com/shop/Main.java` and type in the Run panel.
6. **Tests:** run `src/com/shop/CartTests.java` (11 checks).

Receipts are saved in a `receipts` folder in the project.

Without IntelliJ, from the project folder:

```bash
mkdir -p out && javac -d out $(find src -name '*.java')
cp src/com/shop/web/shop.css src/com/shop/web/shop.js src/com/shop/web/preview.png out/com/shop/web/
java -cp out com.shop.web.WebApp      # or com.shop.Main, or com.shop.CartTests
```

## Coupons

| Code | Discount |
|---|---|
| `SAVE10` | 10% off |
| `STUDENT20` | 20% off |
| `FLAT5` | $5 off orders over $10 |

## Project structure

| Package | Classes | Purpose |
|---|---|---|
| `com.shop` | `Main`, `CartTests` | Console menu and test runner |
| `com.shop.model` | `Product`, `CartItem`, `Discount`, `PercentageDiscount`, `FixedDiscount` | Data objects |
| `com.shop.service` | `Catalog`, `ShoppingCart`, `CouponService`, `ReceiptService` | Shop logic |
| `com.shop.exception` | `OutOfStockException`, `ItemNotFoundException` | Custom errors |
| `com.shop.util` | `InputHelper` | Safe keyboard input |
| `com.shop.web` | `WebApp`, `shop.css`, `shop.js` | Web server, pages and animations |

## Documents

- [Documentation](docs/Documentation.docx)
- [Presentation](docs/OOP_Shop_Presentation.pptx)
- [Presentation notes](docs/Presentation_Notes.docx)

Botokaraev Zafarbek · Woosong University · December 2026

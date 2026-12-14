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
cp src/com/shop/web/*.css src/com/shop/web/*.js src/com/shop/web/*.png out/com/shop/web/
java -cp out com.shop.web.WebApp      # or com.shop.Main, or com.shop.CartTests
```

## Use it as a webpage

**On your phone or another computer on the same Wi-Fi:** start `WebApp` on your computer, then open
`http://<your computer's IP>:8080` on the other device (on a Mac: System Settings → Wi-Fi → Details → IP address).

**From anywhere, with a link:** deploy this repository to a hosting service that runs Docker, such as
[Render](https://render.com). Create a **Web Service**, connect this GitHub repository, choose the **Free** plan
and deploy. Render builds it with the `Dockerfile` and gives you an `onrender.com` link. The app reads the
`PORT` variable the host sets.

Free hosting sleeps when nobody visits, so the first visit can take about a minute. Saved receipts and the cart
are lost when it restarts, and every visitor shares one cart.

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
| `com.shop.web` | `WebApp`, `shop.css`, `shop.js`, `vinyl3d.js` | Web server, pages, animations and the 3D records (three.js, MIT licence, in `three-bundle.js`) |

## Documents

- [Documentation](docs/Documentation.docx)
- [Presentation](docs/OOP_Shop_Presentation.pptx)
- [Presentation notes](docs/Presentation_Notes.docx)

Botokaraev Zafarbek · Woosong University · December 2026

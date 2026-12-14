package com.shop.web;

import com.shop.exception.ItemNotFoundException;
import com.shop.exception.OutOfStockException;
import com.shop.model.CartItem;
import com.shop.model.Discount;
import com.shop.model.Product;
import com.shop.service.Catalog;
import com.shop.service.CouponService;
import com.shop.service.ReceiptService;
import com.shop.service.ShoppingCart;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Web version of the shopping cart, using only the JDK's built-in HTTP server.
 * Run this class, then open http://localhost:8080 in a browser.
 *
 * It reuses the same model and service classes as the console version.
 * Styles and animations live in shop.css and shop.js (same folder).
 * Note: one shared cart for all visitors (enough for a single-user demo).
 */
public class WebApp {
    /** Port 8080 on your own computer; a hosting service can choose another with the PORT variable. */
    private static final int PORT = readPort();
    private static final int MAX_RECENT = 5;

    /** Sort options: key used in the URL, label shown to the user. */
    private static final String[][] SORTS = {
            {"featured", "Featured"},
            {"price-asc", "Price: low to high"},
            {"price-desc", "Price: high to low"},
            {"name", "Name A to Z"}};

    /** Avatar colours: background, text. */
    private static final String[][] AVATAR_COLORS = {
            {"#3d6293", "#ffffff"}, {"#f3c1cc", "#1f3352"}, {"#2f4b73", "#ffffff"},
            {"#a8445f", "#ffffff"}, {"#c9d5e8", "#1f3352"}};

    /** Vinyl colours: mostly black, some coloured pressings. */
    private static final String[] DISCS = {"black", "black", "blush", "black", "denim", "marble"};

    /** Record sleeve colours: background, pattern, text. */
    private static final String[][] SLEEVE_COLORS = {
            {"#3d6293", "#f3c1cc", "#fffcfb"}, {"#1f3352", "#c9476e", "#f3c1cc"},
            {"#f3c1cc", "#1f3352", "#1f3352"}, {"#9db4d6", "#1f3352", "#1f3352"},
            {"#a8445f", "#f3c1cc", "#fffcfb"}, {"#2f4b73", "#9db4d6", "#fffcfb"}};

    // ---- small inline icons
    private static final String ICON_CART = "<svg class='i-cart' viewBox='0 0 24 24' fill='none' stroke='currentColor' "
            + "stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><circle cx='9' cy='20' r='1.5'/>"
            + "<circle cx='18' cy='20' r='1.5'/><path d='M3 4h2l2.4 11h11.2L21 8H6.2'/></svg>";
    private static final String ICON_CHECK = "<svg class='i-check' viewBox='0 0 24 24' fill='none' stroke='currentColor' "
            + "stroke-width='2.5' stroke-linecap='round' stroke-linejoin='round'><path d='M5 12.5l4.5 4.5L19 7.5'/></svg>";
    private static final String ICON_HEART = "<svg viewBox='0 0 24 24' aria-hidden='true'><path d='M12 20.5s-7.5-4.6-9.3-9.4"
            + "C1.5 7.8 3.6 4.5 7 4.5c2 0 3.6 1.1 5 3 1.4-1.9 3-3 5-3 3.4 0 5.5 3.3 4.3 6.6-1.8 4.8-9.3 9.4-9.3 9.4z'/></svg>";
    private static final String ICON_SEARCH = "<svg class='i-search' viewBox='0 0 24 24' fill='none' stroke='currentColor' "
            + "stroke-width='2' stroke-linecap='round' aria-hidden='true'><circle cx='11' cy='11' r='7'/><path d='M20 20l-4-4'/></svg>";
    private static final String ICON_X = "<svg class='i-x' viewBox='0 0 24 24' fill='none' stroke='currentColor' "
            + "stroke-width='2' stroke-linecap='round' aria-hidden='true'><path d='M6 6l12 12M18 6L6 18'/></svg>";
    private static final String ICON_ARROW = "<svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' "
            + "stroke-linecap='round' stroke-linejoin='round' aria-hidden='true'><path d='M5 12h14M13 6l6 6-6 6'/></svg>";
    private static final String ICON_CHEVRON = "<svg class='chev' viewBox='0 0 24 24' fill='none' stroke='currentColor' "
            + "stroke-width='2' stroke-linecap='round' stroke-linejoin='round' aria-hidden='true'><path d='M6 9l6 6 6-6'/></svg>";
    private static final String ICON_PLUS = "<svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2.5' "
            + "stroke-linecap='round' aria-hidden='true'><path d='M12 5v14M5 12h14'/></svg>";
    private static final String ICON_RECEIPT = "<svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' "
            + "stroke-linecap='round' stroke-linejoin='round' aria-hidden='true'><path d='M6 3h12v18l-3-2-3 2-3-2-3 2z'/>"
            + "<path d='M9 8h6M9 12h6'/></svg>";
    private static final String ICON_TAG = "<svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' "
            + "stroke-linecap='round' stroke-linejoin='round' aria-hidden='true'><path d='M3 12V3h9l9 9-9 9z'/>"
            + "<circle cx='7.5' cy='7.5' r='1.5'/></svg>";

    private static final String ICON_PREV = "<svg viewBox='0 0 24 24' fill='currentColor' aria-hidden='true'>"
            + "<path d='M7 5h2v14H7zM20 5v14l-9-7z'/></svg>";
    private static final String ICON_NEXT = "<svg viewBox='0 0 24 24' fill='currentColor' aria-hidden='true'>"
            + "<path d='M15 5h2v14h-2zM4 5v14l9-7z'/></svg>";
    private static final String ICON_PAUSE = "<svg class='i-pause' viewBox='0 0 24 24' fill='currentColor' aria-hidden='true'>"
            + "<path d='M7 5h3.5v14H7zM13.5 5H17v14h-3.5z'/></svg>";
    private static final String ICON_PLAY = "<svg class='i-play' viewBox='0 0 24 24' fill='currentColor' aria-hidden='true'>"
            + "<path d='M7 4.5v15l12-7.5z'/></svg>";
    /** Tonearm drawn in the deck's own pixel space; the pivot is at (90, 24). */
    private static final String TONEARM = "<svg class='tonearm' viewBox='0 0 120 230' aria-hidden='true'>"
            + "<g class='arm'><circle cx='90' cy='24' r='18' class='arm-base'/><circle cx='90' cy='24' r='7' class='arm-pin'/>"
            + "<path d='M90 24 L36 150 L24 168' class='arm-rod'/>"
            + "<rect x='12' y='160' width='22' height='34' rx='4' transform='rotate(28 23 177)' class='arm-head'/>"
            + "<rect x='96' y='6' width='14' height='10' rx='3' class='arm-weight'/></g></svg>";

    private final Catalog catalog = Catalog.createDefault();
    private final ShoppingCart cart = new ShoppingCart();
    private final CouponService coupons = new CouponService();
    private final ReceiptService receipts = new ReceiptService();
    private final Set<Integer> likedIds = new HashSet<>();
    private final LinkedList<String> recentCustomers = new LinkedList<>();
    private int orderCounter = 1;
    private String lastReceipt = "";
    private String lastCustomer = "";

    private static int readPort() {
        try {
            return Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        } catch (NumberFormatException e) {
            return 8080;
        }
    }

    public static void main(String[] args) throws IOException {
        new WebApp().start();
    }

    private void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", this::handleProducts);
        server.createContext("/api/products", this::handleApiProducts);
        server.createContext("/cart", this::handleCart);
        server.createContext("/coupons", this::handleCoupons);
        server.createContext("/receipt", this::handleReceipt);
        server.createContext("/add", this::handleAdd);
        server.createContext("/like", this::handleLike);
        server.createContext("/update", this::handleUpdate);
        server.createContext("/remove", this::handleRemove);
        server.createContext("/coupon", this::handleCoupon);
        server.createContext("/checkout", this::handleCheckout);
        server.createContext("/static/", this::handleStatic);
        server.createContext("/preview.png", ex -> sendResource(ex, "preview.png", "image/png"));
        server.start();
        System.out.println("Shop is running: http://localhost:" + PORT);
        System.out.println("Press the red Stop button in IntelliJ to quit.");
    }

    // ================================================================ pages

    private synchronized void handleProducts(HttpExchange ex) throws IOException {
        if (!ex.getRequestURI().getPath().equals("/")) {
            send(ex, 404, page("Not found",
                    "<p>Page not found. <a href='/'>Back to the shop</a></p>", null, true));
            return;
        }
        Map<String, String> q = parse(ex.getRequestURI().getRawQuery());
        String keyword = q.getOrDefault("q", "").trim();
        String sort = validSort(q.get("sort"));
        int count = findProducts(keyword, sort).size();

        String body = hero()
                + toolbar(keyword, sort)
                + "<p class='sr' id='result-count' aria-live='polite'>" + count + (count == 1 ? " product" : " products") + "</p>"
                + "<div class='grid' id='grid'>" + productGrid(keyword, sort) + "</div>";
        send(ex, 200, page("Products", body, q.get("msg"), false));
    }

    /** Returns only the product cards, for the live search (fetched by shop.js). */
    private synchronized void handleApiProducts(HttpExchange ex) throws IOException {
        Map<String, String> q = parse(ex.getRequestURI().getRawQuery());
        send(ex, 200, productGrid(q.getOrDefault("q", "").trim(), validSort(q.get("sort"))));
    }

    private synchronized void handleCart(HttpExchange ex) throws IOException {
        Map<String, String> q = parse(ex.getRequestURI().getRawQuery());
        String msg = q.get("msg");
        boolean couponError = msg != null && msg.startsWith("Error") && msg.toLowerCase().contains("coupon");

        StringBuilder sb = new StringBuilder();
        if (cart.isEmpty()) {
            sb.append("<p>Your cart is empty. <a class='learn on-light' href='/'>Continue shopping")
              .append(ICON_ARROW).append("</a></p>");
        } else {
            sb.append("<div class='table-wrap'><table><tr><th>Product</th><th>Price</th><th>Quantity</th>")
              .append("<th>Subtotal</th><th><span class='sr'>Remove</span></th></tr>");
            for (CartItem item : cart.getItems()) {
                Product p = item.getProduct();
                String id = String.valueOf(p.getId());
                sb.append("<tr><td>").append(esc(p.getName())).append("</td>")
                  .append("<td>").append(money(p.getPrice())).append("</td>")
                  .append("<td><form class='row-form' method='post' action='/update'>")
                  .append("<input type='hidden' name='id' value='").append(id).append("'>")
                  .append("<label class='sr' for='uq").append(id).append("'>Quantity of ").append(esc(p.getName())).append("</label>")
                  .append("<input id='uq").append(id).append("' type='number' name='qty' min='0' value='")
                  .append(item.getQuantity()).append("'>")
                  .append("<button class='btn'>Update</button></form></td>")
                  .append("<td>").append(money(item.getSubtotal())).append("</td>")
                  .append("<td><form method='post' action='/remove'>")
                  .append("<input type='hidden' name='id' value='").append(id).append("'>")
                  .append("<button class='btn danger'>Remove</button></form></td></tr>");
            }
            sb.append("</table></div>");

            sb.append("<div class='cart-bottom'>").append(cardStack());
            sb.append("<div class='summary'>")
              .append(summaryLine("Subtotal", money(cart.getSubtotal()), ""));
            if (cart.getDiscount() != null) {
                sb.append(summaryLine("Discount (" + esc(cart.getDiscount().describe()) + ")",
                        "-" + money(cart.getDiscountAmount()), ""));
            }
            sb.append(summaryLine("Tax (10%)", money(cart.getTax()), ""))
              .append(summaryLine("Total", money(cart.getTotal()), "total"));

            sb.append("<form class='row-form coupon-form' method='post' action='/coupon'>")
              .append("<label class='sr' for='code'>Coupon code</label>")
              .append("<input id='code' name='code' placeholder='Coupon code' autocomplete='off'")
              .append(couponError ? " class='invalid' aria-invalid='true'" : "")
              .append("><button class='btn'>Apply</button></form>");

            sb.append("<form class='checkout-form' method='post' action='/checkout'>")
              .append("<label class='field' for='name'>Your name</label>")
              .append("<input id='name' name='name' placeholder='Guest' autocomplete='name'>")
              .append("<label class='check'><input type='checkbox' name='save' value='1' checked>")
              .append("<span class='box' aria-hidden='true'><svg viewBox='0 0 16 16'><path d='M3.5 8.5l3 3 6-6.5'/></svg></span>")
              .append("<span>Save a copy of the receipt to a file</span></label>")
              .append("<button class='btn primary'>Checkout</button></form>");
            sb.append("</div></div>");
        }
        send(ex, 200, page("Your cart", sb.toString(), msg, true));
    }

    private synchronized void handleCoupons(HttpExchange ex) throws IOException {
        Map<String, String> q = parse(ex.getRequestURI().getRawQuery());
        StringBuilder sb = new StringBuilder();
        sb.append("<p class='lead'>Enter one of these codes on the cart page. One coupon applies per order.</p>")
          .append("<div class='table-wrap narrow'><table><tr><th>Code</th><th>What you get</th></tr>");
        for (Map.Entry<String, Discount> e : coupons.getAll().entrySet()) {
            sb.append("<tr><td><code>").append(esc(e.getKey())).append("</code></td><td>")
              .append(esc(e.getValue().describe())).append("</td></tr>");
        }
        sb.append("</table></div><p class='after'><a class='learn on-light' href='/cart'>Go to your cart")
          .append(ICON_ARROW).append("</a></p>");
        send(ex, 200, page("Coupons", sb.toString(), q.get("msg"), true));
    }

    private synchronized void handleReceipt(HttpExchange ex) throws IOException {
        Map<String, String> q = parse(ex.getRequestURI().getRawQuery());
        StringBuilder sb = new StringBuilder();
        if (lastReceipt.isEmpty()) {
            sb.append("<p>No order yet. <a class='learn on-light' href='/'>Start shopping").append(ICON_ARROW).append("</a></p>");
        } else {
            boolean fresh = "1".equals(q.get("new"));
            if (fresh) {
                sb.append("<div data-confetti hidden></div>");
            }
            sb.append("<div class='success'>")
              .append("<svg class='check-anim' viewBox='0 0 52 52' aria-hidden='true'>")
              .append("<circle cx='26' cy='26' r='24'/><path d='M15 27l7 7 15-16'/></svg>")
              .append("<div><h3 class='reveal-text'>").append(fresh ? "Order placed" : "Your last order").append("</h3>")
              .append("<p>Thank you, ").append(esc(lastCustomer)).append(". Your receipt is below.</p></div></div>")
              .append("<pre>").append(esc(lastReceipt)).append("</pre>")
              .append("<p><a class='learn on-light' href='/'>Back to the shop").append(ICON_ARROW).append("</a></p>");
        }
        send(ex, 200, page("Receipt", sb.toString(), q.get("msg"), true));
    }

    // ============================================================== actions

    private synchronized void handleAdd(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        boolean ok;
        String msg;
        try {
            Product p = catalog.findById(toInt(f.get("id")));
            int qty = toInt(f.get("qty"));
            cart.addItem(p, qty);
            ok = true;
            msg = "Added " + qty + " x " + p.getName() + " to your cart.";
        } catch (ItemNotFoundException | OutOfStockException | IllegalArgumentException e) {
            ok = false;
            msg = "Error: " + e.getMessage();
        }
        if (wantsJson(ex)) {
            sendJson(ex, "{\"ok\":" + ok + ",\"message\":" + json(msg) + ",\"count\":" + cart.getTotalQuantity()
                    + ",\"total\":" + plain(cart.getTotal()) + "}");
        } else {
            redirect(ex, "/", msg);
        }
    }

    /** Likes or un-likes a product (heart button). */
    private synchronized void handleLike(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        try {
            int id = toInt(f.get("id"));
            Product p = catalog.findById(id);
            boolean liked;
            if (likedIds.contains(id)) {
                likedIds.remove(id);
                liked = false;
            } else {
                likedIds.add(id);
                liked = true;
            }
            if (wantsJson(ex)) {
                sendJson(ex, "{\"ok\":true,\"liked\":" + liked + "}");
            } else {
                redirect(ex, "/", liked ? "You liked " + p.getName() + "." : "Removed your like from " + p.getName() + ".");
            }
        } catch (ItemNotFoundException | IllegalArgumentException e) {
            if (wantsJson(ex)) {
                sendJson(ex, "{\"ok\":false,\"message\":" + json("Error: " + e.getMessage()) + "}");
            } else {
                redirect(ex, "/", "Error: " + e.getMessage());
            }
        }
    }

    private synchronized void handleUpdate(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        String msg;
        try {
            cart.updateQuantity(toInt(f.get("id")), toInt(f.get("qty")));
            msg = "Cart updated.";
        } catch (ItemNotFoundException | OutOfStockException | IllegalArgumentException e) {
            msg = "Error: " + e.getMessage();
        }
        redirect(ex, "/cart", msg);
    }

    private synchronized void handleRemove(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        String msg;
        try {
            cart.removeItem(toInt(f.get("id")));
            msg = "Item removed.";
        } catch (ItemNotFoundException | IllegalArgumentException e) {
            msg = "Error: " + e.getMessage();
        }
        redirect(ex, "/cart", msg);
    }

    private synchronized void handleCoupon(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        Discount d = coupons.find(f.getOrDefault("code", ""));
        String msg;
        if (d == null) {
            msg = "Error: invalid coupon code.";
        } else {
            cart.applyDiscount(d);
            msg = "Coupon applied: " + d.describe();
        }
        redirect(ex, "/cart", msg);
    }

    private synchronized void handleCheckout(HttpExchange ex) throws IOException {
        Map<String, String> f = form(ex);
        if (cart.isEmpty()) {
            redirect(ex, "/cart", "Error: your cart is empty.");
            return;
        }
        String name = f.getOrDefault("name", "").trim();
        if (name.isEmpty()) {
            name = "Guest";
        }
        boolean save = "1".equals(f.get("save"));
        for (CartItem item : cart.getItems()) {
            item.getProduct().reduceStock(item.getQuantity());
        }
        int orderNumber = orderCounter;
        lastReceipt = receipts.build(cart, name, orderNumber);
        lastCustomer = name;
        String msg = "Order #" + orderNumber + " placed.";
        if (save) {
            try {
                msg += " Receipt saved to " + receipts.save(lastReceipt, orderNumber) + ".";
            } catch (IOException e) {
                msg = "Error: order placed, but the receipt could not be saved (" + e.getMessage() + ").";
            }
        }
        addRecentCustomer(name);
        orderCounter++;
        cart.clear();
        redirect(ex, "/receipt?new=1", msg);
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String name = ex.getRequestURI().getPath().substring("/static/".length());
        switch (name) {
            case "shop.css":
                sendResource(ex, name, "text/css; charset=utf-8");
                break;
            case "shop.js":
            case "vinyl3d.js":
            case "three-bundle.js": // three.js 3D library (MIT licence), bundled so no internet is needed
                sendResource(ex, name, "application/javascript; charset=utf-8");
                break;
            default:
                ex.sendResponseHeaders(404, -1);
                ex.close();
        }
    }


    // ======================================================== page sections

    private String hero() {
        int count = catalog.getAll().size();
        StringBuilder sb = new StringBuilder();
        sb.append("<section class='hero' aria-labelledby='hero-title'>")
          .append("<div class='hero-text'><p class='eyebrow mono'>OOP Shop \u00B7 Section 001</p>")
          .append("<h2 id='hero-title' class='hero-title'><span class='hl'>Every classmate,</span> ")
          .append("<em class='hl'>one dollar.</em></h2>")
          .append("<p class='hero-lead'>With 13 possible grades, ").append(count).append(" classmates can be graded in ")
          .append("<span class='num'>").append(gradeCombinations(count)).append("</span> different ways. ")
          .append("This shop prices every one of them the same.</p>")
          .append("<p class='shimmer'>Use STUDENT20 for 20% off your order</p>")
          .append("<a class='learn' href='/coupons'>See all coupons").append(ICON_ARROW).append("</a></div>")
          .append("<div class='hero-foot'><p class='mono'>No. 001 \u00B7 The Classmate Wall</p>")
          .append("<div class='people'>");
        if (recentCustomers.isEmpty()) {
            sb.append("<p class='mono'>No orders yet \u00B7 be the first</p>");
        } else {
            sb.append("<p class='mono'>Recent customers</p><ul class='avatars'>");
            for (String n : recentCustomers) {
                String[] c = AVATAR_COLORS[Math.floorMod(n.toLowerCase().hashCode(), AVATAR_COLORS.length)];
                sb.append("<li><span class='av' aria-hidden='true' style='background:").append(c[0])
                  .append(";color:").append(c[1]).append("'>").append(esc(initials(n))).append("</span>")
                  .append("<span class='av-name'>").append(esc(n)).append("</span></li>");
            }
            sb.append("</ul>");
        }
        sb.append("</div><p class='mono'>").append(count).append(" records \u00B7 one shelf \u00B7 $1 each</p>")
          .append("</div></section>");
        return sb.toString();
    }

    /** 13 to the power n, with thousands separators (BigInteger: the number is too big for a long). */
    private static String gradeCombinations(int n) {
        return String.format("%,d", java.math.BigInteger.valueOf(13).pow(n));
    }


    private String toolbar(String keyword, String sort) {
        StringBuilder sb = new StringBuilder("<div class='toolbar'>");
        // search box: the magnifier icon swaps to an X once there is text to clear
        sb.append("<form class='search").append(keyword.isEmpty() ? "" : " has-text")
          .append("' method='get' action='/' role='search'>")
          .append("<div class='search-field'><label class='sr' for='q'>Search products</label>")
          .append("<input id='q' name='q' type='text' autocomplete='off' placeholder='Search name or category' value='")
          .append(esc(keyword)).append("'>")
          .append("<button type='button' class='search-clear' aria-label='Clear search'")
          .append(keyword.isEmpty() ? " disabled" : "").append(">")
          .append(ICON_SEARCH).append(ICON_X).append("</button></div>")
          .append("<input type='hidden' name='sort' id='sort' value='").append(sort).append("'>")
          .append("<button class='btn search-go'>Search</button></form>");

        // sort dropdown: the pill morphs into the menu
        sb.append("<div class='dd'><div class='dd-panel'>")
          .append("<button type='button' class='dd-trigger' aria-expanded='false' aria-controls='sort-menu'>")
          .append("<span class='dd-k'>Sort</span><span class='dd-label'>").append(esc(sortLabel(sort))).append("</span>")
          .append(ICON_CHEVRON).append("</button><div class='dd-menu' id='sort-menu'>");
        for (String[] s : SORTS) {
            sb.append("<a class='dd-opt' href='/?sort=").append(s[0]);
            if (!keyword.isEmpty()) {
                sb.append("&amp;q=").append(urlEnc(keyword));
            }
            sb.append("' data-sort='").append(s[0]).append("'");
            if (s[0].equals(sort)) {
                sb.append(" aria-current='true'");
            }
            sb.append("><span>").append(esc(s[1])).append("</span>").append(ICON_CHECK).append("</a>");
        }
        sb.append("</div></div></div></div>");
        return sb.toString();
    }

    /**
     * The record wall: a stage (sleeve, spinning vinyl, tonearm, info and buttons)
     * above a shelf of vinyl spines split into three sections. shop.js fills the stage
     * with whichever spine is clicked.
     */
    private String productGrid(String keyword, String sort) {
        List<Product> list = findProducts(keyword, sort);
        if (list.isEmpty()) {
            return "<p class='empty'>No classmates match \u201C" + esc(keyword) + "\u201D.</p>";
        }
        StringBuilder sb = new StringBuilder("<div class='wall'>");
        sb.append("<div class='stage'>")
          .append("<div class='stage-info' id='stage-info' aria-live='polite'></div>")
          .append("<div class='deck-wrap' aria-hidden='true'><div class='deck'>")
          .append("<div class='deck-record'><div class='deck-vinyl'>").append(vinyl("")).append("</div>")
          .append("<div class='deck-sleeve tilt'></div></div>")
          .append(TONEARM)
          .append("</div></div>")
          .append("<div class='player' aria-label='Now playing'>")
          .append("<span class='pl-thumb' aria-hidden='true'></span>")
          .append("<span class='pl-text'><b class='pl-name'></b><span class='pl-sub mono'></span></span>")
          .append("<button type='button' class='pl-btn pl-prev' aria-label='Previous record'>").append(ICON_PREV).append("</button>")
          .append("<button type='button' class='pl-btn pl-pause' aria-label='Pause'>").append(ICON_PAUSE).append(ICON_PLAY).append("</button>")
          .append("<button type='button' class='pl-btn pl-next' aria-label='Next record'>").append(ICON_NEXT).append("</button>")
          .append("</div></div>");

        int perPart = (list.size() + 2) / 3; // three sections, rounded up
        sb.append("<div class='shelf-scroll'><div class='shelf'>");
        int part = 1;
        for (int start = 0; start < list.size(); start += perPart) {
            List<Product> chunk = list.subList(start, Math.min(start + perPart, list.size()));
            sb.append("<div class='shelf-part'><div class='spines' role='list' aria-label='Section ").append(part).append("'>");
            for (Product p : chunk) {
                sb.append(productCard(p));
            }
            sb.append("</div><p class='part-label mono'>Section ").append(part).append(" \u00B7 ")
              .append(chunk.size()).append(chunk.size() == 1 ? " record" : " records")
              .append("</p></div>");
            part++;
        }
        sb.append("<i class='case-end' aria-hidden='true'></i>"); // right wall of the bookcase
        return sb.append("</div></div></div>").toString();
    }




    /**
     * One classmate as a vinyl spine on the shelf. The spine shows only the name and
     * stock; the sleeve art and the full detail (info + buttons) ride along hidden
     * and are moved onto the stage when the spine is chosen.
     */
    private String productCard(Product p) {
        boolean soldOut = p.getStock() == 0;
        boolean liked = likedIds.contains(p.getId());
        String id = String.valueOf(p.getId());
        String no = String.format("%02d", p.getId());
        String stockClass = soldOut ? "stock out" : (p.getStock() <= 2 ? "stock low" : "stock");
        String name = esc(p.getName());
        int h = Math.floorMod(p.getName().hashCode(), 1000);
        String[] colors = SLEEVE_COLORS[h % SLEEVE_COLORS.length];
        int thickness = 36 + (h / 7) % 3 * 4; // 36, 40 or 44 px: single and double LPs
        String disc = DISCS[(h / 11) % DISCS.length];  // the colour of the vinyl inside
        int style = (h / 3) % 4;                          // four spine designs, like real labels
        boolean peek = h % 3 == 1;                        // some records stick out of their sleeve

        StringBuilder sb = new StringBuilder();
        sb.append("<article class='spine sv-").append(style).append(" disc-").append(disc)
          .append("' role='listitem' data-id='").append(id).append("' data-tip='").append(name)
          .append(" \u00B7 ").append(esc(stockText(p))).append("' style='--c1:").append(colors[0])
          .append(";--c2:").append(colors[1]).append(";--fg:").append(colors[2]).append(";--w:").append(thickness).append("px'>")
          .append(peek ? "<span class='spine-peek' aria-hidden='true'></span>" : "")
          .append("<button type='button' class='spine-btn' aria-pressed='false' aria-label='")
          .append(name).append(", ").append(esc(stockText(p))).append("'>")
          .append("<span class='spine-stock mono").append(soldOut || p.getStock() <= 2 ? " low" : "").append("'>")
          .append(soldOut ? "0" : String.valueOf(p.getStock())).append("</span>")
          .append("<span class='spine-name'>").append(name).append("</span>")
          .append("<span class='spine-logo' aria-hidden='true'></span>")
          .append("<span class='spine-no mono' aria-hidden='true'>").append(no).append("</span></button>")
          .append("<div class='rec-art art-").append(h % 4).append("' aria-hidden='true'>")
          .append("<span class='rec-init'>").append(esc(initials(p.getName())))
          .append("</span><span class='rec-no mono'>No. ").append(no).append("</span>")
          .append("<span class='rec-sticker'><b>$1</b><span>OOP<br>Shop</span></span>")
          .append("<span class='rec-title mono'>").append(name).append("</span></div>")

          .append("<div class='rec-detail'>")
          .append("<p class='eyebrow mono'>").append(esc(p.getCategory())).append(" \u00B7 No. ").append(no).append("</p>")
          .append("<h3 class='rd-name'>").append(name).append("</h3>")
          .append("<p class='rd-meta mono'>Section 001 \u00B7 33\u2153 rpm</p>")
          .append("<p class='price'>").append(money(p.getPrice())).append("</p>")
          .append("<p class='").append(stockClass).append("'>").append(stockText(p)).append("</p>")
          .append("<div class='rd-actions'>")
          .append("<form class='like-form' method='post' action='/like'>")
          .append("<input type='hidden' name='id' value='").append(id).append("'>")
          .append("<button class='like' aria-pressed='").append(liked).append("' aria-label='Like ").append(name).append("'>")
          .append(ICON_HEART).append("</button></form>")
          .append("<form class='add-form' method='post' action='/add'>")
          .append("<input type='hidden' name='id' value='").append(id).append("'>")
          .append("<label class='sr' for='qty").append(id).append("'>Quantity of ").append(name).append("</label>")
          .append("<input id='qty").append(id).append("' type='number' name='qty' value='1' min='1'")
          .append(soldOut ? " disabled" : "").append(">")
          .append("<button class='btn add-btn'").append(soldOut ? " disabled" : "").append(">")
          .append("<span class='icon-swap' aria-hidden='true'>").append(ICON_CART).append(ICON_CHECK).append("</span>")
          .append("<span class='swap'><span class='swap-cur'>").append(soldOut ? "Sold out" : "Add to cart")
          .append("</span></span></button></form></div></div></article>");
        return sb.toString();
    }


    /**
     * A detailed vinyl disc. Inside v-spin (which rotates): grooves with track gaps, the rim,
     * and a printed label with text around its edge. Outside it (still): the light reflections.
     */
    private static String vinyl(String labelText) {
        return "<span class='vinyl' aria-hidden='true'><span class='v-spin'>"
                + "<span class='v-label'><svg class='v-ring' viewBox='0 0 100 100'><defs>"
                + "<path id='v-arc' d='M50,50 m-39,0 a39,39 0 1,1 78,0 a39,39 0 1,1 -78,0'/></defs>"
                + "<text><textPath href='#v-arc'>OOP SHOP RECORDS \u00B7 SIDE A \u00B7 33\u2153 RPM \u00B7 STEREO \u00B7 SECTION 001 \u00B7</textPath></text>"
                + "</svg><span class='v-init'>" + esc(labelText) + "</span><span class='v-name'></span><span class='v-side'>A</span></span>"
                + "</span><span class='v-sheen'></span><span class='v-iris'></span></span>";
    }


    /** A fanned stack of the last (up to 3) items in the cart. Decorative: the table has the same data. */
    private String cardStack() {
        List<CartItem> items = cart.getItems();
        int n = Math.min(3, items.size());
        List<CartItem> top = items.subList(items.size() - n, items.size());
        // per card: rest rotation, hover x, hover y, hover rotation
        String[][] v;
        if (n == 1) {
            v = new String[][]{{"0deg", "0px", "-6px", "0deg"}};
        } else if (n == 2) {
            v = new String[][]{{"-5deg", "-60px", "0px", "-8deg"}, {"0deg", "60px", "0px", "8deg"}};
        } else {
            v = new String[][]{{"-6deg", "-95px", "0px", "-10deg"}, {"3deg", "0px", "-12px", "0deg"},
                    {"0deg", "95px", "0px", "10deg"}};
        }
        int qty = cart.getTotalQuantity();
        StringBuilder sb = new StringBuilder("<div class='stack-wrap'><p>")
                .append(qty).append(qty == 1 ? " item" : " items").append(" in your cart</p>")
                .append("<div class='stack' aria-hidden='true'>");
        for (int i = 0; i < n; i++) {
            CartItem it = top.get(i);
            sb.append("<div class='stack-card' style='--r:").append(v[i][0]).append(";--hx:").append(v[i][1])
              .append(";--hy:").append(v[i][2]).append(";--hr:").append(v[i][3]).append("'>")
              .append("<b>").append(esc(it.getProduct().getName())).append("</b>")
              .append("<span>×").append(it.getQuantity()).append(" · ").append(money(it.getSubtotal()))
              .append("</span></div>");
        }
        sb.append("</div></div>");
        return sb.toString();
    }

    private static String summaryLine(String label, String value, String cls) {
        return "<p" + (cls.isEmpty() ? "" : " class='" + cls + "'") + "><span>" + label
                + "</span><b data-pop>" + value + "</b></p>";
    }

    // ============================================================= the page

    private String page(String title, String body, String msg, boolean heading) {
        String desc = "OOP Shop: an online shopping cart built in Java for the OOP class. Every classmate is $1.";
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang='en'><head><meta charset='utf-8'>")
          .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
          .append("<title>").append(esc(title)).append(" - OOP Shop</title>")
          .append("<meta name='description' content='").append(esc(desc)).append("'>")
          .append("<meta name='theme-color' content='#0f1828'>")
          .append("<meta property='og:type' content='website'>")
          .append("<meta property='og:title' content='OOP Shop'>")
          .append("<meta property='og:description' content='").append(esc(desc)).append("'>")
          .append("<meta property='og:image' content='/preview.png'>")
          .append("<meta name='twitter:card' content='summary_large_image'>")
          .append("<link rel='icon' href=\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E")
          .append("%3Crect width='32' height='32' rx='6' fill='%231f3352'/%3E%3Crect x='7' y='20' width='18' height='4' ")
          .append("fill='%23f3c1cc'/%3E%3C/svg%3E\">")
          .append("<link rel='stylesheet' href='/static/shop.css'>")
          .append("<script>document.documentElement.classList.add('js')</script>")
          .append("<script src='/static/shop.js' defer></script>")
          .append("<script type='module' src='/static/vinyl3d.js'></script>")
          .append("</head><body>")
          .append("<div class='room' aria-hidden='true'><div class='blobs'><span></span><span></span><span></span></div></div>")
          .append("<canvas class='grade-field' aria-hidden='true'></canvas>")
          .append("<a class='skip' href='#main'>Skip to content</a>")
          .append("<header class='on-dark'><h1><a href='/'>OOP Shop</a></h1><nav aria-label='Main'>")
          .append("<a href='/'>Products</a>")
          .append("<a href='/cart' class='cart-link'>Cart <span class='badge' id='cart-count'>").append(cart.getTotalQuantity())
          .append("</span><span class='cart-total' id='cart-total' data-value='").append(plain(cart.getTotal())).append("'>")
          .append(money(cart.getTotal())).append("</span></a>")
          .append("<a href='/coupons'>Coupons</a>")
          .append("<a href='/receipt'>Last receipt</a></nav></header>")
          .append("<main id='main'>");
        if (heading) {
            sb.append("<h2 class='reveal-text'>").append(esc(title)).append("</h2>");
        }
        sb.append(body).append("</main>");

        // toasts (server messages arrive as ?msg=...)
        sb.append("<div class='toasts on-dark' id='toasts' aria-live='polite'>");
        if (msg != null && !msg.isEmpty()) {
            sb.append("<div class='toast").append(msg.startsWith("Error") ? " error" : "").append("'><p>")
              .append(esc(msg)).append("</p><button type='button' class='toast-x' aria-label='Dismiss'>×</button></div>");
        }
        sb.append("</div>");

        // gooey quick-links button
        sb.append("<div class='fab on-dark' id='fab'>")
          .append("<div class='fab-goo' aria-hidden='true'><span class='b b0'></span><span class='b b1'></span>")
          .append("<span class='b b2'></span><span class='b b3'></span></div>")
          .append("<div class='fab-items' id='fab-items'>")
          .append("<a class='fi fi1' href='/cart' tabindex='-1'>").append(ICON_CART).append("<span class='fi-label'>Cart</span></a>")
          .append("<a class='fi fi2' href='/receipt' tabindex='-1'>").append(ICON_RECEIPT).append("<span class='fi-label'>Last receipt</span></a>")
          .append("<a class='fi fi3' href='/coupons' tabindex='-1'>").append(ICON_TAG).append("<span class='fi-label'>Coupons</span></a>")
          .append("</div><button type='button' class='fab-main' aria-expanded='false' aria-controls='fab-items' ")
          .append("aria-label='Quick links'>").append(ICON_PLUS).append("</button></div>")
          .append("<svg class='defs' width='0' height='0' aria-hidden='true'><defs>")
          .append("<filter id='goo' x='-50%' y='-50%' width='200%' height='200%'>")
          .append("<feGaussianBlur in='SourceGraphic' stdDeviation='8' result='blur'/>")
          .append("<feColorMatrix in='blur' mode='matrix' values='1 0 0 0 0  0 1 0 0 0  0 0 1 0 0  0 0 0 20 -9' result='goo'/>")
          .append("<feComposite in='SourceGraphic' in2='goo' operator='atop'/></filter></defs></svg>");

        sb.append("</body></html>");
        return sb.toString();
    }

    // ============================================================== helpers

    private List<Product> findProducts(String keyword, String sort) {
        List<Product> list = keyword.isEmpty() ? catalog.getAll() : catalog.search(keyword);
        switch (sort) {
            case "price-asc":
                list.sort(Comparator.comparingDouble(Product::getPrice));
                break;
            case "price-desc":
                list.sort(Comparator.comparingDouble(Product::getPrice).reversed());
                break;
            case "name":
                list.sort(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
                break;
            default:
                break; // featured = catalog order
        }
        return list;
    }

    private static String validSort(String s) {
        for (String[] option : SORTS) {
            if (option[0].equals(s)) {
                return s;
            }
        }
        return "featured";
    }

    private static String sortLabel(String key) {
        for (String[] option : SORTS) {
            if (option[0].equals(key)) {
                return option[1];
            }
        }
        return SORTS[0][1];
    }

    private void addRecentCustomer(String name) {
        recentCustomers.removeIf(n -> n.equalsIgnoreCase(name));
        recentCustomers.addFirst(name);
        while (recentCustomers.size() > MAX_RECENT) {
            recentCustomers.removeLast();
        }
    }

    private static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && sb.length() < 2; i++) {
            if (!parts[i].isEmpty()) {
                sb.appendCodePoint(Character.toUpperCase(parts[i].codePointAt(0)));
            }
        }
        return sb.toString();
    }

    /** Urgency is said in words, not only with colour. */
    private static String stockText(Product p) {
        if (p.getStock() == 0) {
            return "Sold out";
        }
        if (p.getStock() <= 2) {
            return "Only " + p.getStock() + " left";
        }
        return p.getStock() + " in stock";
    }

    private static int toInt(String s) {
        try {
            return Integer.parseInt(s == null ? "" : s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a whole number");
        }
    }

    /** Money always with a dot for decimals, whatever the computer's language is. */
    private static String money(double v) {
        return String.format(java.util.Locale.US, "$%,.2f", v);
    }

    /** A plain number for JSON and data attributes, e.g. 4.40 */
    private static String plain(double v) {
        return String.format(java.util.Locale.US, "%.2f", v);
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Text as a JSON string literal. */
    private static String json(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20 || c == '<' || c == '>') {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }

    private static String urlEnc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return s; // UTF-8 always exists
        }
    }

    private static boolean wantsJson(HttpExchange ex) {
        String accept = ex.getRequestHeaders().getFirst("Accept");
        return accept != null && accept.contains("application/json");
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int n;
        while ((n = in.read(chunk)) > 0) {
            buf.write(chunk, 0, n);
        }
        return buf.toByteArray();
    }

    private static Map<String, String> form(HttpExchange ex) throws IOException {
        return parse(new String(readAll(ex.getRequestBody()), StandardCharsets.UTF_8));
    }

    private static Map<String, String> parse(String data) {
        Map<String, String> map = new HashMap<>();
        if (data == null || data.isEmpty()) {
            return map;
        }
        for (String pair : data.split("&")) {
            int eq = pair.indexOf('=');
            String k = eq < 0 ? pair : pair.substring(0, eq);
            String v = eq < 0 ? "" : pair.substring(eq + 1);
            try {
                map.put(URLDecoder.decode(k, "UTF-8"), URLDecoder.decode(v, "UTF-8"));
            } catch (java.io.UnsupportedEncodingException | IllegalArgumentException e) {
                // skip a malformed pair
            }
        }
        return map;
    }

    private static void redirect(HttpExchange ex, String path, String msg) throws IOException {
        String loc = path;
        if (msg != null) {
            loc += (path.contains("?") ? "&" : "?") + "msg=" + urlEnc(msg);
        }
        ex.getResponseHeaders().set("Location", loc);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }

    private static void send(HttpExchange ex, int status, String html) throws IOException {
        sendBytes(ex, status, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendJson(HttpExchange ex, String body) throws IOException {
        sendBytes(ex, 200, "application/json; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendBytes(HttpExchange ex, int status, String type, byte[] bytes) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Sends a file that sits next to this class (shop.css, shop.js, preview.png). */
    private static void sendResource(HttpExchange ex, String name, String type) throws IOException {
        try (InputStream in = WebApp.class.getResourceAsStream(name)) {
            if (in == null) {
                ex.sendResponseHeaders(404, -1);
                ex.close();
                return;
            }
            sendBytes(ex, 200, type, readAll(in));
        }
    }
}

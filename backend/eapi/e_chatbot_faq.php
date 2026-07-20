<?php
/**
 * API: ZippyBOT Chatbot FAQ
 * Path: eapi/e_chatbot_faq.php
 * Method: GET (no auth required)
 *
 * Returns all active predefined questions + answers for the chatbot screen.
 *
 * Response:
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "faqs": [
 *     { "id": 1, "question": "What are the delivery charges?", "answer": "..." },
 *     ...
 *   ]
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

header('Content-Type: application/json');

// Auto-create table + seed default FAQs on first run
$mysqli->query("CREATE TABLE IF NOT EXISTS `tbl_chatbot_faq` (
    `id`         INT(11)      NOT NULL AUTO_INCREMENT,
    `question`   VARCHAR(500) NOT NULL,
    `answer`     TEXT         NOT NULL,
    `sort_order` INT(11)      NOT NULL DEFAULT 0,
    `status`     TINYINT(1)   NOT NULL DEFAULT 1,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// Seed defaults if table is empty
$count = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_chatbot_faq")->fetch_assoc();
if (intval($count['cnt']) === 0) {
    $defaults = [
        [1,  "What are the delivery charges?",     "Delivery charges depend on your location and restaurant. Typically, it ranges from ₹20 to ₹100. Check during checkout for exact charges."],
        [2,  "Can I track my order?",              "Yes! Once your order is accepted by the restaurant, you can track your delivery boy's live location on the map screen."],
        [3,  "Do you offer vegetarian options?",   "Yes! You can filter vegetarian items in the menu. Look for the 'Veg Only' filter on the restaurant page."],
        [4,  "What is the minimum order value?",   "The minimum order value varies by restaurant, usually between ₹100–₹200. You'll see this during checkout."],
        [5,  "How long is the delivery time?",     "Delivery time depends on the restaurant and your location. Typically 20–45 minutes. You'll see the estimated time after placing your order."],
        [6,  "Can I cancel my order?",             "You can cancel your order before it is accepted by the restaurant. Once accepted, cancellation may not be possible. Go to Order History to cancel."],
        [7,  "Do you have daily offers?",          "Yes! Check out the 'Offers' section to see daily deals and discounts from your favorite restaurants."],
    ];
    $stmt = $mysqli->prepare("INSERT INTO tbl_chatbot_faq (sort_order, question, answer) VALUES (?, ?, ?)");
    foreach ($defaults as $row) {
        $stmt->bind_param("iss", $row[0], $row[1], $row[2]);
        $stmt->execute();
    }
    $stmt->close();
}

$result = $mysqli->query("SELECT id, question, answer FROM tbl_chatbot_faq WHERE status = 1 ORDER BY sort_order ASC, id ASC");

$faqs = [];
while ($row = $result->fetch_assoc()) {
    $faqs[] = [
        "id"       => intval($row['id']),
        "question" => $row['question'],
        "answer"   => $row['answer'],
    ];
}

echo json_encode([
    "ResponseCode" => "200",
    "Result"       => "true",
    "ResponseMsg"  => "FAQ list fetched successfully",
    "faqs"         => $faqs
]);

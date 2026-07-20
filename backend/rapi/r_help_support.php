<?php
/**
 * API: Help & Support — Delivery Boy
 * Path: rapi/r_help_support.php
 *
 * POST  action=submit   → submit a new support ticket
 * GET   action=history  → get ticket history for a rider
 *
 * ── Submit Ticket ──────────────────────────────────────────────
 * POST body:
 * {
 *   "action":    "submit",
 *   "rider_id":  5,
 *   "subject":   "App not working",
 *   "message":   "I cannot accept orders since yesterday"
 * }
 *
 * ── Ticket History ─────────────────────────────────────────────
 * GET params:
 *   action=history&rider_id=5
 */

require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$jwt_claims = validateJwtOptional();

// Auto-create table if not exists
$mysqli->query("CREATE TABLE IF NOT EXISTS `tbl_help_support` (
  `id`           INT(11) NOT NULL AUTO_INCREMENT,
  `rider_id`     INT(11) NOT NULL,
  `rider_name`   VARCHAR(255) NOT NULL DEFAULT '',
  `rider_mobile` VARCHAR(20)  NOT NULL DEFAULT '',
  `subject`      VARCHAR(255) NOT NULL DEFAULT '',
  `message`      TEXT         NOT NULL,
  `status`       ENUM('open','in_progress','resolved') NOT NULL DEFAULT 'open',
  `admin_reply`  TEXT         DEFAULT NULL,
  `replied_at`   DATETIME     DEFAULT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rider_id` (`rider_id`),
  KEY `idx_status`   (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

$method = $_SERVER['REQUEST_METHOD'];

if ($method === 'POST') {
    $data     = json_decode(file_get_contents('php://input'), true);
    $action   = isset($data['action']) ? trim($data['action']) : 'submit';
    if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
        $rider_id = intval($jwt_claims['rider_id']);
    } else {
        $rider_id = isset($data['rider_id']) ? intval($data['rider_id']) : 0;
    }

    if ($rider_id <= 0) {
        echo json_encode(["ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "rider_id is required"]);
        exit;
    }

    // Fetch rider info
    $rider = $mysqli->query("SELECT id, title, mobile FROM tbl_rider WHERE id = {$rider_id} LIMIT 1")->fetch_assoc();
    if (!$rider) {
        echo json_encode(["ResponseCode" => "404", "Result" => "false", "ResponseMsg" => "Rider not found"]);
        exit;
    }

    if ($action === 'submit') {
        $subject = (isset($data['subject']) && trim($data['subject']) !== '')
                   ? trim($mysqli->real_escape_string($data['subject']))
                   : 'General Support';
        $message = isset($data['message']) ? trim($mysqli->real_escape_string($data['message'])) : '';

        if ($message === '') {
            echo json_encode(["ResponseCode" => "400", "Result" => "false", "ResponseMsg" => "message is required"]);
            exit;
        }

        $rider_name   = $mysqli->real_escape_string($rider['title']);
        $rider_mobile = $mysqli->real_escape_string($rider['mobile']);
        $created_at   = date('Y-m-d H:i:s');

        $insert = $mysqli->query("INSERT INTO tbl_help_support
            (rider_id, rider_name, rider_mobile, subject, message, status, created_at)
            VALUES ({$rider_id}, '{$rider_name}', '{$rider_mobile}', '{$subject}', '{$message}', 'open', '{$created_at}')");

        if ($insert) {
            echo json_encode([
                "ResponseCode" => "200",
                "Result"       => "true",
                "ResponseMsg"  => "Your support request has been submitted. We will get back to you soon.",
                "ticket_id"    => $mysqli->insert_id
            ]);
        } else {
            echo json_encode(["ResponseCode" => "500", "Result" => "false", "ResponseMsg" => "Failed to submit ticket: " . $mysqli->error]);
        }
        exit;
    }

    echo json_encode(["ResponseCode" => "400", "Result" => "false", "ResponseMsg" => "Invalid action"]);
    exit;
}

if ($method === 'GET') {
    $action   = isset($_GET['action']) ? trim($_GET['action']) : '';
    if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
        $rider_id = intval($jwt_claims['rider_id']);
    } else {
        $rider_id = isset($_GET['rider_id']) ? intval($_GET['rider_id']) : 0;
    }

    if ($rider_id <= 0) {
        echo json_encode(["ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "rider_id is required"]);
        exit;
    }

    if ($action === 'history') {
        $result  = $mysqli->query("SELECT id, subject, message, status, admin_reply, replied_at, created_at
                                   FROM tbl_help_support
                                   WHERE rider_id = {$rider_id}
                                   ORDER BY created_at DESC
                                   LIMIT 50");
        $tickets = [];
        while ($row = $result->fetch_assoc()) {
            $tickets[] = [
                "ticket_id"   => $row['id'],
                "subject"     => $row['subject'],
                "message"     => $row['message'],
                "status"      => $row['status'],
                "admin_reply" => $row['admin_reply'] ?? '',
                "replied_at"  => $row['replied_at'] ?? '',
                "created_at"  => $row['created_at']
            ];
        }

        echo json_encode([
            "ResponseCode" => "200",
            "Result"       => "true",
            "ResponseMsg"  => "Tickets fetched successfully",
            "total"        => count($tickets),
            "tickets"      => $tickets
        ]);
        exit;
    }

    echo json_encode(["ResponseCode" => "400", "Result" => "false", "ResponseMsg" => "Invalid action"]);
    exit;
}

echo json_encode(["ResponseCode" => "405", "Result" => "false", "ResponseMsg" => "Method not allowed"]);

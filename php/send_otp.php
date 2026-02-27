<?php
/**
 * ESPRIT WALLET – OTP Email Sender (PHP Mailer)
 * 
 * 🔧 SETUP INSTRUCTIONS:
 * 1. Place this file in: C:\xampp\htdocs\espritwallet\send_otp.php
 * 2. Open a terminal in that folder: cd C:\xampp\htdocs\espritwallet
 * 3. Install PHPMailer: composer require phpmailer/phpmailer
 * 4. Configure the SMTP settings below (lines 95-98).
 */

// Debug log file
$logFile = 'otp_debug.log';
date_default_timezone_set('Africa/Tunis');

function logMsg($msg)
{
    global $logFile;
    $date = date('Y-m-d H:i:s');
    file_put_contents($logFile, "[$date] $msg" . PHP_EOL, FILE_APPEND);
}

// ── Check PHPMailer installation ────────────────────────
if (!file_exists('vendor/autoload.php')) {
    $err = 'CRITICAL: vendor/autoload.php not found. Run "composer require phpmailer/phpmailer"';
    logMsg($err);
    echo json_encode(['status' => 'error', 'message' => $err]);
    exit;
}

require 'vendor/autoload.php';

use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\SMTP;
use PHPMailer\PHPMailer\Exception;

// ── Read POST parameters ────────────────────────────────
$email = isset($_POST['email']) ? trim($_POST['email']) : '';
$otp = isset($_POST['otp']) ? trim($_POST['otp']) : '';
$purpose = isset($_POST['purpose']) ? trim($_POST['purpose']) : '';

if (empty($email) || empty($otp)) {
    logMsg("Failed: Missing parameters (Email: $email)");
    echo json_encode(['status' => 'error', 'message' => 'Missing email or OTP']);
    exit;
}

// ── Determine email subject and body ────────────────────
if ($purpose === 'LOGIN_2FA') {
    $subject = 'ESPRIT WALLET – Code de vérification 2FA';
    $heading = 'Vérification en deux étapes';
    $message_text = 'Utilisez ce code pour compléter votre connexion :';
}
elseif ($purpose === 'PASSWORD_RESET') {
    $subject = 'ESPRIT WALLET – Réinitialisation du mot de passe';
    $heading = 'Réinitialisation du mot de passe';
    $message_text = 'Utilisez ce code pour réinitialiser votre mot de passe :';
}
else {
    $subject = 'ESPRIT WALLET – Vérification de votre email';
    $heading = 'Vérification de votre email';
    $message_text = 'Utilisez ce code pour vérifier votre adresse email :';
}

// ── Build HTML email body ───────────────────────────────
$body = "
<!DOCTYPE html>
<html>
<head><meta charset='UTF-8'></head>
<body style='font-family: Segoe UI, Arial, sans-serif; background-color: #F4F6FA; margin: 0; padding: 40px;'>
    <div style='max-width: 480px; margin: auto; background: #FFFFFF; border-radius: 16px; 
                box-shadow: 0 4px 20px rgba(0,0,0,0.08); overflow: hidden;'>
        
        <div style='background: linear-gradient(135deg, #0A1628, #0F2847); padding: 30px; text-align: center;'>
            <h1 style='color: #FFFFFF; margin: 0; font-size: 22px;'>💳 ESPRIT WALLET</h1>
            <p style='color: #00D4AA; margin: 5px 0 0; font-size: 14px;'>$heading</p>
        </div>
        
        <div style='padding: 35px 30px; text-align: center;'>
            <p style='color: #4A5568; font-size: 15px;'>$message_text</p>
            
            <div style='background: #F4F6FA; border-radius: 12px; padding: 20px; 
                        margin: 25px 0; display: inline-block;'>
                <span style='font-size: 36px; font-weight: bold; color: #0A84FF; 
                             letter-spacing: 8px;'>$otp</span>
            </div>
            
            <p style='color: #7A8BA0; font-size: 13px;'>
                Ce code expire dans <strong>10 minutes</strong>.<br>
                Si vous n'avez pas fait cette demande, ignorez cet email.
            </p>
        </div>
        
        <div style='background: #F7FAFC; padding: 20px; text-align: center; 
                    border-top: 1px solid #E2E8F0;'>
            <p style='color: #A0AEC0; font-size: 12px; margin: 0;'>
                © 2026 ESPRIT WALLET – Gestion des Comptes
            </p>
        </div>
    </div>
</body>
</html>";

// ═════════════════════════════════════════════════════════
//  SEND EMAIL via PHPMailer (SMTP)
// ═════════════════════════════════════════════════════════

$mail = new PHPMailer(true);

try {
    // ── SMTP Configuration ──────────────────────────────
    // ⚠️ IMPORTANT: You must configure this section!
    // For Gmail: Use 'smtp.gmail.com', port 587, STARTTLS.
    // PASSWORD MUST BE AN "APP PASSWORD", NOT YOUR GOOGLE ACCOUNT PASSWORD.
    // Generate here: https://myaccount.google.com/apppasswords

    $mail->isSMTP();
    $mail->Host = 'smtp.gmail.com';
    $mail->SMTPAuth = true;
    $mail->Username = 'sahlimouhib118@gmail.com'; // <--- REPLACE THIS
    $mail->Password = 'fxme duji uuoc ekoc'; // <--- REPLACE THIS (16 chars)
    $mail->SMTPSecure = PHPMailer::ENCRYPTION_STARTTLS;
    $mail->Port = 587;
    $mail->CharSet = 'UTF-8';

    // ── Sender / Recipient ──────────────────────────────
    // Use the SAME email as Username or a verified alias
    $mail->setFrom($mail->Username, 'ESPRIT WALLET Security');
    $mail->addAddress($email);

    // ── Email content ───────────────────────────────────
    $mail->isHTML(true);
    $mail->Subject = $subject;
    $mail->Body = $body;
    $mail->AltBody = "Code: $otp";

    $mail->send();
    logMsg("Success: Email sent to $email");
    echo json_encode(['status' => 'success', 'message' => 'Email sent']);

}
catch (Exception $e) {
    logMsg("Error: " . $mail->ErrorInfo);
    echo json_encode([
        'status' => 'error',
        'message' => 'Mailer Error: ' . $mail->ErrorInfo
    ]);
}
?>

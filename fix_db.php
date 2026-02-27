<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
if ($mysqli->connect_error) {
    die("Connection failed: " . $mysqli->connect_error);
}

// Check if column exists
$result = $mysqli->query("SHOW COLUMNS FROM users LIKE 'face_model_path'");
if ($result->num_rows == 0) {
    $mysqli->query("ALTER TABLE users ADD COLUMN face_model_path VARCHAR(255) AFTER two_factor_enabled");
    echo "Column face_model_path added successfully.\n";
}
else {
    echo "Column face_model_path already exists.\n";
}

$mysqli->close();
?>

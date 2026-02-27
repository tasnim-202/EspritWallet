<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
if ($mysqli->connect_error) {
    die("Connection failed: " . $mysqli->connect_error);
}

$result = $mysqli->query("DESCRIBE accounts");
if ($result) {
    while ($row = $result->fetch_assoc()) {
        echo $row['Field'] . "\n";
    }
}
else {
    echo "Error describing accounts: " . $mysqli->error . "\n";
}

$mysqli->close();
?>

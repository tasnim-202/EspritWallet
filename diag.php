<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
if ($mysqli->connect_error) {
    die("Connection failed: " . $mysqli->connect_error);
}

$tables = [];
$res = $mysqli->query("SHOW TABLES");
while ($row = $res->fetch_row()) {
    $tables[] = $row[0];
}
echo "Tables in esprit_wallet: " . implode(", ", $tables) . "\n\n";

foreach (['banks', 'users', 'accounts', 'cheques'] as $t) {
    if (in_array($t, $tables)) {
        echo "Table $t exists. Columns:\n";
        $res = $mysqli->query("DESCRIBE $t");
        while ($row = $res->fetch_assoc()) {
            echo " - " . $row['Field'] . " (" . $row['Type'] . ")\n";
        }
    }
    else {
        echo "Table $t MISSING!\n";
    }
}
$mysqli->close();
?>

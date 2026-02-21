<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
if ($mysqli->connect_error) {
    die("Connection failed: " . $mysqli->connect_error);
}

$sql = file_get_contents('database/complaints_schema.sql');
// Remove comments and multi-query
if ($mysqli->multi_query($sql)) {
    do {
        if ($res = $mysqli->store_result()) {
            $res->free();
        }
    } while ($mysqli->more_results() && $mysqli->next_result());
    echo "SQL script executed successfully!\n";
}
else {
    echo "Error executing SQL: " . $mysqli->error . "\n";
}
$mysqli->close();
?>

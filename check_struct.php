<?php
$mysqli = new mysqli("localhost", "root", "", "esprit_wallet");
$res = $mysqli->query("SHOW CREATE TABLE users");
$row = $res->fetch_row();
echo $row[1];
$mysqli->close();
?>

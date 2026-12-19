-- Add a simulated cash choice to existing databases. No real cash is collected by this demo app.
INSERT IGNORE INTO payment_method (method_name) VALUES ('Cash (demo)');

var MAX_ATTEMPTS = 30;

output.tokenAttempts = (output.tokenAttempts || 0) + 1;

var pattern = new RegExp("/" + LINK_PATH + "\\?token=([^\\s&]+)");
var found = json(http.get(MAILPIT_URL + "/api/v1/search?query=" + encodeURIComponent("to:" + EMAIL)).body);

for (var i = 0; found.messages && i < found.messages.length && !output.linkToken; i++) {
  var message = json(http.get(MAILPIT_URL + "/api/v1/message/" + found.messages[i].ID).body);
  var match = pattern.exec(message.Text);
  if (match) {
    output.linkToken = match[1];
  }
}

if (!output.linkToken && output.tokenAttempts >= MAX_ATTEMPTS) {
  throw new Error("No mail with a /" + LINK_PATH + " link reached " + EMAIL + " after " + MAX_ATTEMPTS + " looks into Mailpit");
}

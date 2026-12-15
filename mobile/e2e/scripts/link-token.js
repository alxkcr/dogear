var MAX_ATTEMPTS = 30;

output.tokenAttempts = (output.tokenAttempts || 0) + 1;

var found = json(http.get(MAILPIT_URL + "/api/v1/search?query=" + encodeURIComponent("to:" + EMAIL)).body);

if (found.messages && found.messages.length > 0) {
  var message = json(http.get(MAILPIT_URL + "/api/v1/message/" + found.messages[0].ID).body);
  var match = /\/verify-email\?token=([^\s&]+)/.exec(message.Text);
  if (!match) {
    throw new Error("The mail to " + EMAIL + " holds no verification link");
  }
  output.verificationToken = match[1];
} else if (output.tokenAttempts >= MAX_ATTEMPTS) {
  throw new Error("No verification mail reached " + EMAIL + " after " + MAX_ATTEMPTS + " looks into Mailpit");
}

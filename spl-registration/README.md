# SPL Season 4 registration

| File | What it is |
|---|---|
| `index.html` | The registration page players use |
| `admin.html` | Your private page to see registrations and check payments |
| `server.js` | Serves both pages and saves every registration on your own server |
| `install.sh` | Sets it all up with one command |
| `shastrarth/` | Only in the zip: connects the 3 quiz questions to Shastrarth on the same server |

Opened as plain files, both pages are previews: nothing is sent, and the admin page shows made-up people.

## 1. Before you install

- In `index.html`, the `CONFIG` block near the top has the fees, age rules, payment ID and lists. The server reads the same block, so you only change it there. **Set the Toddler cut-off date** in `ageRules`.
- The payment QR belongs to the current `upiId` only. If you change the ID, the QR disappears until a new one is made.
- `links` in the same block has the WhatsApp groups and the app link on the last screen. When the app is on Google Play, paste its link into `playStore`.
- Choose an address, such as `spl.yourdomain.in`, and point it to your server's IP address where you manage the domain.

## 2. Install

Copy this folder to the server, open a terminal in it, and run:

```
sudo bash install.sh spl.yourdomain.in
```

It needs a Debian or Ubuntu server. It runs as its own service beside your other sites, sets up HTTPS through nginx or Caddy, and prints the two links and the **admin password**. The password is shown only once.

Then send one test registration with a ₹1 payment, find it in the admin page, and delete it.

**Don't share the registration page before this works.** The payment QR is real, but a preview page records nothing.

To update later, copy the new files over and run the same command again. All registrations stay.

## 3. Shastrarth accounts and the quiz

General + Student players confirm their email with a code, then choose a password and username. That makes a normal Shastrarth account, so the same details work in the app. Toddler players skip this.

If the email already has a Shastrarth account, the page shows it, asks "Is this you?" and takes the existing password. "Forgot it?" sends a code and lets them choose a new password, which also changes it in the app.

- The codes are sent by Shastrarth, so its email settings must work, and its own limits apply: by default 200 sign-up codes a day for new emails, and 40 new accounts a day from one network. For a busy day, raise `OTP_NEW_PER_DAY` and `SIGNUPS_PER_NETWORK` in Shastrarth's settings. Your email provider has a daily limit too.
- If Shastrarth is down, General + Student players can't register until it is back.
- One email can register one player.
- After registering, each player gets 3 solo questions. They come only from **archived** questions, never from live duels, so keep some questions archived.
- A Shastrarth update replaces one of the changed files. After each update, run `sudo bash shastrarth/connect.sh` again, or copy `spl.js` and the two lines marked "SPL page" from the server's `index.js` into your own source.

## 4. Check registrations

Open `https://spl.yourdomain.in/admin` and sign in.

- **Check payments** opens everyone still waiting, one after another. Mark one and the next opens; **Undo** is there for a few seconds. On a computer, `V` marks verified, `P` marks a problem and the arrow keys move.
- **Auction slides** shows each player full screen with photo, name, class and specialisation, never numbers or addresses. It follows your filters, so choose Payment: Verified first to show only paid players.
- New registrations appear by themselves about once a minute.
- **More** has the Excel download, a copy of all WhatsApp numbers for making a group, and sign out.

Sign-in lasts six hours, or until you close the tab. For a new password (it stops the old one and signs everyone out):

```
sudo spl-new-password
```

## 5. Where everything is

| What | Where on the server |
|---|---|
| Registrations, photos, payment screenshots | `/var/lib/spl-registration` |
| Nightly backups, last 14 | `/var/lib/spl-registration-backups` |
| Log | `sudo journalctl -u spl-registration -n 50` |

Deleted registrations move to the `deleted` folder and their pictures stay. After the event, remove both folders above: they hold addresses, birth dates and phone numbers, many of them children's. The backups are on the same server, so copy one somewhere else now and then.

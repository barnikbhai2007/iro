# SPL Season 4 registration

| File | What it is |
|---|---|
| `index.html` | The registration page players use |
| `admin.html` | Your private page to see registrations and check payments |
| `server.js` | Serves both pages and saves every registration on your own server |
| `install.sh` | Sets it all up with one command |

Opened as plain files, both pages are previews: nothing is sent, and the admin page shows made-up people.

## 1. Before you install

- In `index.html`, the `CONFIG` block near the top has the fees, age rules, payment ID and lists. The server reads the same block, so you only change it there. **Set the Toddler cut-off date** in `ageRules`.
- The payment QR belongs to the current `upiId` only. If you change the ID, the QR disappears until a new one is made.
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

## 3. Check registrations

Open `https://spl.yourdomain.in/admin` and sign in.

- **Check payments** opens everyone still waiting, one after another. Mark one and the next opens; **Undo** is there for a few seconds. On a computer, `V` marks verified, `P` marks a problem and the arrow keys move.
- **Auction slides** shows each player full screen with photo, name, class and specialisation, never numbers or addresses. It follows your filters, so choose Payment: Verified first to show only paid players.
- New registrations appear by themselves about once a minute.
- **More** has the Excel download, a copy of all WhatsApp numbers for making a group, and sign out.

Sign-in lasts six hours, or until you close the tab. For a new password (it stops the old one and signs everyone out):

```
sudo spl-new-password
```

## 4. Where everything is

| What | Where on the server |
|---|---|
| Registrations, photos, payment screenshots | `/var/lib/spl-registration` |
| Nightly backups, last 14 | `/var/lib/spl-registration-backups` |
| Log | `sudo journalctl -u spl-registration -n 50` |

Deleted registrations move to the `deleted` folder and their pictures stay. After the event, remove both folders above: they hold addresses, birth dates and phone numbers, many of them children's. The backups are on the same server, so copy one somewhere else now and then.

# SPL Season 4 registration

- `index.html`: the registration page players use.
- `admin.html`: your private page to see registrations and check payments.
- `apps-script/Code.gs`: saves entries to a Google Sheet and pictures to a private Drive folder.

## 1. Fill in your details

Open `index.html` and edit the `CONFIG` block near the top: `upiId`, `payeeName`, `helpContact`. The payment QR belongs to the current `upiId` only; if you change the ID, the QR disappears until a new one is made. The fees, the date-of-birth rule for each page (`ageRules`), specialisations and classes are there too. **Set the Toddler cut-off date** in `ageRules`. If you change a fee or an age rule, change it at the top of `apps-script/Code.gs` as well.

## 2. Connect a Google Sheet

1. Go to [script.google.com](https://script.google.com), make a new project, and paste in all of `apps-script/Code.gs`.
2. Choose `setup` in the toolbar, press **Run**, and allow access. The log shows links to your new Sheet and photo folder, and the **admin password**. It is shown only once, so save it somewhere safe.
3. Press **Deploy > New deployment > Web app**. Set *Execute as* to **Me** and *Who has access* to **Anyone**, then deploy.
4. Copy the web app link (it ends in `/exec`) into `endpoint` in `CONFIG`, in **both** `index.html` and `admin.html`.

Until `endpoint` is filled in, the registration page says it is a preview and sends nothing, and the admin page shows made-up sample data. **Don't share the registration page before this step**: the payment QR is real, but nothing would be recorded.

If you change `Code.gs` later, use **Deploy > Manage deployments > Edit > New version** so the link stays the same.

## 3. Check registrations

Open `admin.html` and sign in with the admin password. You can see each person's details, photo and payment screenshot, mark a payment **Verified** or **Problem**, add a note, message them on WhatsApp, and download the list for Excel. Marks and notes are saved in the Sheet.

- **Check payments** opens everyone still waiting, one after another. Mark one and the next opens; **Undo** is there for a few seconds. On a computer, `V` marks verified, `P` marks a problem and the arrow keys move.
- **Auction slides** shows each player full screen with photo, name, class and specialisation, never numbers or addresses. It follows your filters, so choose Payment: Verified first to show only paid players.
- New registrations appear by themselves about once a minute.
- **More** has the Excel download, a copy of all WhatsApp numbers for making a group, and sign out.

Sign-in lasts six hours, or until you close the tab. Lost the password, or someone who had it has left? Run `newAdminPassword` in Apps Script: it shows a new one, stops the old one and signs everyone out.

## 4. Put it online

You can share one link for everyone, or add `#toddler` or `#general` to the end to open that page directly.

Upload `index.html` and `admin.html` to any web host, such as Netlify Drop, or turn on GitHub Pages for this repository. Send yourself one test registration, then delete that row and its two pictures.

The Sheet and folder hold addresses, birth dates and phone numbers, many of them children's. Share them only with the people who need them.

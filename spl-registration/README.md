# SPL Season 4 registration

`index.html` is the whole site. `apps-script/Code.gs` saves entries to a Google Sheet.

## 1. Fill in your details

Open `index.html` and edit the `CONFIG` block near the top: `upiId`, `payeeName`, `helpContact`. The payment QR belongs to the current `upiId` only; if you change the ID, the QR disappears until a new one is made. The fees, the date-of-birth rule for each page (`ageRules`), specialisations and classes are there too. **Set the Toddler cut-off date** in `ageRules`. If you change a fee or an age rule, change it at the top of `apps-script/Code.gs` as well.

## 2. Connect a Google Sheet

1. Go to [script.google.com](https://script.google.com), make a new project, and paste in all of `apps-script/Code.gs`.
2. Choose `setup` in the toolbar, press **Run**, and allow access. The log shows links to your new Sheet and photo folder.
3. Press **Deploy > New deployment > Web app**. Set *Execute as* to **Me** and *Who has access* to **Anyone**, then deploy.
4. Copy the web app link (it ends in `/exec`) into `endpoint` in `CONFIG`.

Until `endpoint` is filled in, the page says it is a preview and sends nothing.

If you change `Code.gs` later, use **Deploy > Manage deployments > Edit > New version** so the link stays the same.

## 3. Put it online

You can share one link for everyone, or add `#toddler` or `#general` to the end to open that page directly.

Upload `index.html` to any web host, such as Netlify Drop, or turn on GitHub Pages for this repository. Send yourself one test registration, then delete that row and its two pictures.

The Sheet and folder hold addresses, birth dates and phone numbers, many of them children's. Share them only with the people who need them.

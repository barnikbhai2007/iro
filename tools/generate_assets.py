#!/usr/bin/env python3
"""Draws every texture, model, blockstate and language file of Wizarding Craft.

    python3 -m pip install -r tools/requirements.txt
    python3 tools/generate_assets.py

The results go straight into src/main/resources/assets/wizardingcraft. Running it again gives the
same files, byte for byte, so only real changes show up in git.
"""
from assetgen import fx, lang
from assetgen.output import Output


def main():
    out = Output()
    fx.write(out)
    lang.write(out)
    out.save()


if __name__ == '__main__':
    main()

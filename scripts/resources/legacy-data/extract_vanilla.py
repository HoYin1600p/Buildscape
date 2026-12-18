"""Extract data/ and version.json from a vanilla client jar. usage: extract_vanilla.py <jar> <outdir>"""
import sys, zipfile, os

jar, out = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(jar) as z:
    for n in z.namelist():
        if (n.startswith('data/') and not n.endswith('/')) or n == 'version.json':
            if '..' in n:
                continue
            dest = os.path.join(out, n)
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            with open(dest, 'wb') as fh:
                fh.write(z.read(n))
print('done', out)

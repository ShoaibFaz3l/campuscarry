import os
import subprocess
from markdown_it import MarkdownIt

md_path = r"c:\Users\HP\Downloads\campuscarry-complete_final\CampusCarry_Project_Report.md"
html_path = r"c:\Users\HP\Downloads\campuscarry-complete_final\CampusCarry_Project_Report.html"
pdf_path = r"c:\Users\HP\Downloads\campuscarry-complete_final\CampusCarry_Project_Report.pdf"

with open(md_path, "r", encoding="utf-8") as f:
    text = f.read()

# Enable table extension in markdown-it
md = MarkdownIt("commonmark").enable("table")
content_html = md.render(text)

# Academic styling matching SGGSIE&T report
full_html = f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>CampusCarry Project Report</title>
<style>
  @page {{
    size: A4;
    margin: 25mm 20mm 25mm 25mm;
  }}
  
  body {{
    font-family: 'Times New Roman', Times, serif;
    font-size: 12pt;
    line-height: 1.5;
    color: #111;
    background: #fff;
    margin: 0;
    padding: 0;
  }}

  h1 {{
    font-size: 18pt;
    text-align: center;
    text-transform: uppercase;
    margin-top: 20px;
    margin-bottom: 15px;
    font-weight: bold;
    page-break-after: avoid;
  }}

  h2 {{
    font-size: 15pt;
    margin-top: 18px;
    margin-bottom: 10px;
    font-weight: bold;
    page-break-after: avoid;
  }}

  h3 {{
    font-size: 13pt;
    margin-top: 14px;
    margin-bottom: 8px;
    font-weight: bold;
    page-break-after: avoid;
  }}

  h4 {{
    font-size: 12pt;
    margin-top: 10px;
    margin-bottom: 6px;
    font-weight: bold;
    page-break-after: avoid;
  }}

  p {{
    text-align: justify;
    margin-bottom: 10px;
    text-indent: 0;
  }}

  table {{
    width: 100%;
    border-collapse: collapse;
    margin: 15px 0;
    font-size: 10.5pt;
    page-break-inside: avoid;
  }}

  table, th, td {{
    border: 1px solid #333;
  }}

  th {{
    background-color: #f2f2f2;
    padding: 8px;
    text-align: left;
    font-weight: bold;
  }}

  td {{
    padding: 7px 8px;
    vertical-align: top;
  }}

  hr {{
    border: 0;
    page-break-after: always;
    height: 0;
    margin: 0;
  }}

  div[style*="page-break-after"] {{
    page-break-after: always;
  }}

  pre {{
    background-color: #f8f9fa;
    border: 1px solid #ddd;
    border-radius: 4px;
    padding: 10px;
    font-family: 'Courier New', Courier, monospace;
    font-size: 9pt;
    line-height: 1.3;
    overflow-x: auto;
    page-break-inside: avoid;
  }}

  code {{
    font-family: 'Courier New', Courier, monospace;
    font-size: 9.5pt;
    background-color: #f4f4f4;
    padding: 1px 4px;
    border-radius: 3px;
  }}

  ul, ol {{
    margin-top: 5px;
    margin-bottom: 10px;
    padding-left: 25px;
  }}

  li {{
    margin-bottom: 5px;
    text-align: justify;
  }}

  .text-center {{
    text-align: center;
  }}
</style>
</head>
<body>
{content_html}
</body>
</html>
"""

with open(html_path, "w", encoding="utf-8") as f:
    f.write(full_html)

print("HTML generated successfully at:", html_path)

# Execute Edge headless print-to-pdf
edge_exe = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
cmd = [
    edge_exe,
    "--headless",
    "--no-sandbox",
    "--disable-dev-shm-usage",
    "--disable-gpu",
    "--run-all-compositor-stages-before-draw",
    f"--print-to-pdf={pdf_path}",
    html_path
]

print("Executing Microsoft Edge headless print-to-pdf...")
res = subprocess.run(cmd, capture_output=True, text=True)
if os.path.exists(pdf_path):
    size_kb = os.path.getsize(pdf_path) / 1024
    print(f"SUCCESS: PDF generated at: {pdf_path} ({size_kb:.2f} KB)")
else:
    print("FAILED to generate PDF:", res.stderr)

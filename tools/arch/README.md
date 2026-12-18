# Architecture page

The architecture page draws Otto's parts from the code: the apps and the backend, the modules and their imports, the ports and their adapters, the import rules, and the Rails routes and tables. The diagrams and the prose come from `notes.json`, which people write. Everything else comes from the code.

## Build it

```
python tools/arch/build_page.py                    # writes build/arch/index.html
python tools/arch/build_page.py /tmp/arch.html     # writes to a path you choose
python tools/arch/extract.py > /tmp/arch.json      # prints only what the code says
```

Open the file in a browser. It needs no server. CI builds the page on every pull request and uploads it as the `architecture-page` artifact of the `repo-check` job.

## Check it

```
python tools/arch/check.py
python tools/arch/check_selftest.py
```

`check.py` compares the notes with the code. It fails, and names each problem, when:

- a note names a module, port, class, Rails class or table that the code lacks
- a module has no `what`, `why` or `talks` note, or a port has no note
- a diagram box or arrow names something that is not in its view, or a box links to a page the page cannot show

CI runs both. When you add, rename or remove a module, a port or a table, update `notes.json` in the same pull request.

## The files

| File | Job |
| --- | --- |
| `extract.py` | Turns the repository into one JSON document. The other `*.py` files beside it each read one part. |
| `notes.json` | The diagrams, the prose for each module, port, class and table, and the glossary. |
| `page.html` | The page template, with its CSS and JavaScript. `build_page.py` fills in the two data slots. |
| `check.py` | The drift check. |

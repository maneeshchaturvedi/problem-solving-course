-- Convert Pandoc `::: fold` divs into accessible interactive <details class="fold"> accordions.
-- Also wrap tables in <div class="table-wrap"> for clean mobile scrolling.

function Div(el)
  if el.classes:includes("fold") then
    local summary_html = "Show details"
    local body_blocks = {}
    for i, blk in ipairs(el.content) do
      if i == 1 and blk.t == "Para" then
        local txt = pandoc.utils.stringify(blk)
        if txt ~= "" then
          summary_html = txt
        end
      else
        table.insert(body_blocks, blk)
      end
    end
    -- Escape HTML entities in summary
    summary_html = summary_html
      :gsub("&", "&amp;")
      :gsub("<", "&lt;")
      :gsub(">", "&gt;")
    local out = {
      pandoc.RawBlock("html", '<details class="fold"><summary>' .. summary_html .. '</summary><div class="fold-body">'),
    }
    for _, b in ipairs(body_blocks) do
      table.insert(out, b)
    end
    table.insert(out, pandoc.RawBlock("html", "</div></details>"))
    return out
  end
  return el
end

function Table(el)
  return {
    pandoc.RawBlock("html", '<div class="table-wrap">'),
    el,
    pandoc.RawBlock("html", "</div>"),
  }
end

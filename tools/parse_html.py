from html.parser import HTMLParser

class MyHTMLParser(HTMLParser):
    def handle_data(self, data):
        if data.strip():
            print(data.strip())

parser = MyHTMLParser()
with open('/home/cinnamon/.gemini/antigravity-cli/brain/6ceb4cc5-5e35-405f-9f92-08c135f9d79e/.system_generated/steps/1070/content.md', 'r') as f:
    parser.feed(f.read())

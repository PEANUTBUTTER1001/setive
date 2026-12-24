import sys,os
os.chdir(os.environ.get('OUT') or os.path.join(os.path.dirname(os.path.abspath(__file__)),'.out'))
from PIL import Image
out,cols,*n=sys.argv[1:]
im=[Image.open('shots/'+x+'.png').convert('RGB') for x in n];c=int(cols)
w=max(i.width for i in im)+12;h=max(i.height for i in im)+12
s=Image.new('RGB',(w*c,h*((len(im)+c-1)//c)),'#777')
for k,i in enumerate(im):s.paste(i,(k%c*w,k//c*h))
s.save('shots/'+out+'.png')

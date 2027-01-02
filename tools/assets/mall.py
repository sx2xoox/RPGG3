"""침식된 백화점: 때 묻은 석재 발코니, 깨진 유리 난간, 멈춘 에스컬레이터, 주황 비상구, 무너진 천창."""
from mesh import *
from kit import *
import mobs, erosion
from mobs import CY, cluster, crack, Pen

NAME = '새마루백화점'
RUST = ['#5a3a2a', '#7a4a30', '#935c38']
SHOPS = (('wear', '여성 의류', '#7c4a58'), ('suit', '신사 정장', '#3c4a5e'), ('shoe', '구두', '#6b4a33'), ('bag', '가방', '#5d5a3c'), ('watch', '시계 · 보석', '#3a3f46'), ('makeup', '화장품', '#8a5a62'),
         ('kids', '아동복', '#4f6b52'), ('book', '문구 · 서적', '#4a5a6e'), ('kitchen', '주방용품', '#70583a'), ('sports', '운동용품', '#3f6268'), ('food', '식품관', '#7a3f34'), ('cafe', '찻집', '#5a4a3c'))


def textures():
    stone = lambda c='#a39d90': Tex(16, c=c)
    def wall(c='#a39d90'): t = stone(c); t.r(0, 0, 16, 1, lum(c, .14)); t.r(0, 15, 16, 1, lum(c, -.28)); t.r(0, 0, 1, 16, lum(c, -.14)); t.r(2, 3, 9, 5, lum(c, .05)); t.r(7, 9, 7, 4, lum(c, -.05)); return t
    wall().save('block/mall_wall')
    t = wall(); t.r(3, 0, 5, 10, '#8c8068'); t.r(4, 0, 2, 14, '#7a6a50'); t.r(11, 0, 3, 6, '#918671'); t.save('block/mall_wall_b')      # 물이 스민 자국
    t = wall(); t.poly([(4, 3), (11, 2), (15, 7), (13, 13), (6, 14), (2, 9)], '#6b655b'); t.poly([(5, 5), (11, 4), (13, 8), (11, 12), (6, 12), (4, 9)], '#56514a')      # 떨어진 마감 밑의 벽돌
    for y in (6, 9): t.r(5, y, 7, 2, '#7a5446')
    t.save('block/mall_wall_c')
    # 발코니 앞면: 위아래 몰딩이 있는 밝은 석재
    def fascia(): c = '#b6b2a6'; t = Tex(16, c=c); t.r(0, 0, 16, 3, lum(c, .16)); t.r(0, 3, 16, 1, lum(c, -.3)); t.r(0, 12, 16, 1, lum(c, -.22)); t.r(0, 13, 16, 3, lum(c, -.08)); t.r(0, 4, 1, 8, lum(c, -.15)); return t
    fascia().save('block/mall_fascia')
    t = fascia(); t.r(3, 4, 4, 9, '#8f8166'); t.r(4, 4, 2, 12, '#7c6849'); t.r(11, 3, 3, 6, '#9b9078'); t.save('block/mall_fascia_b')
    t = fascia(); t.poly([(0, 7), (4, 5), (9, 8), (16, 5), (16, 16), (0, 16)], '#4a4641')      # 아래가 떨어져 철근이 보인다
    for x in (2, 6, 10, 14): t.r(x, 8, 1, 8, RUST[1])
    t.r(0, 12, 16, 1, RUST[2]); t.save('block/mall_fascia_c')
    def floor(c='#8d8a82'): t = Tex(16, c=c); t.r(0, 0, 16, 1, lum(c, .12)); t.r(0, 0, 1, 16, lum(c, .07)); t.r(0, 15, 16, 1, lum(c, -.35)); t.r(15, 0, 1, 16, lum(c, -.3)); t.r(3, 2, 8, 5, lum(c, .05)); t.r(6, 9, 7, 4, lum(c, -.06)); return t
    floor().save('block/mall_floor'); floor('#7c7973').save('block/mall_floor_d')
    t = floor(); erosion_lines(t, [(0, 6), (4, 7), (7, 4), (12, 8), (15, 7)], [(7, 4), (6, 0)], [(12, 8), (10, 15)]); t.save('block/mall_floor_b')
    t = floor(); t.poly([(16, 5), (16, 16), (6, 16), (8, 11), (12, 9)], '#55514a'); t.poly([(16, 9), (16, 16), (10, 16), (12, 12)], '#45413b'); erosion_lines(t, [(8, 11), (4, 8), (3, 0)]); t.save('block/mall_floor_c')
    c = '#c2beb3'; t = Tex(16, c=c); t.r(0, 0, 16, 1, lum(c, .18)); t.r(0, 15, 16, 1, lum(c, -.25)); t.r(0, 7, 16, 1, lum(c, -.16)); t.r(0, 8, 16, 1, lum(c, .1)); t.r(7, 0, 1, 7, lum(c, -.14)); t.r(15, 8, 1, 7, lum(c, -.14)); t.save('block/mall_stone')
    t.r(2, 0, 4, 9, '#a39a86'); t.r(3, 0, 2, 14, '#948871'); t.r(11, 8, 3, 7, '#aba391'); t.save('block/mall_stone_b')
    c = '#4b4a4c'; t = Tex(16, c=c); t.r(0, 0, 16, 1, lum(c, .2)); t.r(0, 15, 16, 1, lum(c, -.3)); t.r(0, 0, 1, 16, lum(c, -.2)); t.r(4, 3, 8, 6, lum(c, .06)); t.save('block/mall_base')
    t = Tex(176, 56, '#d9d4c4'); t.r(0, 0, 176, 8, '#4a5a6e'); t.r(0, 48, 176, 8, '#4a5a6e'); t.text('영업을 종료했습니다', 84, 28, font('Galmuri14', 15), '#26282b'); t.r(150, 8, 4, 22, '#b9a98f'); t.save('block/mall_notice')
    c = '#7d8183'; t = Tex(16, c=c)      # 셔터 살
    for y in range(0, 16, 4): t.r(0, y, 16, 1, lum(c, .24)); t.r(0, y + 2, 16, 1, lum(c, -.14)); t.r(0, y + 3, 16, 1, lum(c, -.38))
    t.save('block/mall_slat'); t.r(3, 1, 5, 3, RUST[1]); t.r(5, 4, 3, 5, RUST[1]); t.r(6, 9, 2, 4, RUST[0]); t.r(11, 12, 4, 3, RUST[2]); t.save('block/mall_slat_b')
    big, mid = font('Galmuri14', 15), font('Galmuri11-Bold', 12)
    for k, ko, c in SHOPS:
        t = Tex(96, 24, c); t.r(0, 0, 96, 2, lum(c, .18)); t.r(0, 22, 96, 2, lum(c, -.35)); t.text(ko, 48, 12, big, '#cfc8b6', 1)
        x = 8 + len(k) * 7 % 40; t.r(x, 0, 4, 9, lum(c, -.22)); t.r(x + 1, 0, 2, 14, '#6d5440'); t.r(70, 15, 12, 7, lum(c, -.16)); t.save(f'block/mall_sign_{k}')
    t = Tex(64, 20, '#e8702a'); t.r(0, 0, 64, 2, '#ff9a52'); t.r(0, 18, 64, 2, '#b04a18'); t.r(4, 4, 9, 12, '#fff0dc'); t.r(6, 6, 2, 2, '#e8702a'); t.r(5, 9, 5, 2, '#e8702a'); t.r(6, 11, 2, 3, '#e8702a'); t.r(9, 12, 2, 2, '#e8702a'); t.text('비상구', 38, 10, font('Galmuri11-Bold', 12), '#fff0dc', 1); t.save('block/mall_exit')
    t = Tex(240, 48, c=(0, 0, 0, 0)); t.text(NAME, 122, 26, font('Galmuri14', 30), '#3a3733', 4); t.text(NAME, 120, 24, font('Galmuri14', 30), '#d7cfb8', 4); t.save('block/mall_name')
    t = Tex(48, 144, '#8c3a30'); t.r(0, 0, 48, 3, '#a85548'); t.r(4, 0, 2, 144, '#7a3028'); t.r(42, 0, 2, 144, '#7a3028')
    for i, ch in enumerate('영업종료'): t.text(ch, 24, 22 + i * 26, font('Galmuri14', 15), '#e5dcc8')
    t.text('그동안', 24, 122, font('Galmuri9', 10), '#d8c8b0'); t.text('감사했습니다', 24, 133, font('Galmuri7' if False else 'Galmuri9', 10), '#d8c8b0'); t.poly([(0, 144), (48, 144), (48, 138), (34, 141), (20, 137), (8, 142), (0, 139)], (0, 0, 0, 0)); t.save('block/mall_banner')
    t = Tex(192, 40, '#a8352c'); t.r(0, 0, 192, 3, '#c9574a'); t.r(0, 37, 192, 3, '#7f2720'); t.text('상설 할인전', 96, 20, font('Galmuri14', 30), '#f2e6cf', 2); t.poly([(150, 40), (192, 40), (192, 27), (176, 33), (165, 31)], (0, 0, 0, 0)); t.save('block/mall_event')
    t = Tex(48, 32, '#d3cbb6'); t.r(0, 0, 48, 7, '#9c3a30'); t.text('층별 안내', 24, 4, font('Galmuri7' if False else 'Galmuri9', 10), '#f0e8d4')
    for i, c in enumerate(('#7c4a58', '#3c4a5e', '#70583a', '#4f6b52', '#7a3f34')): t.r(4, 10 + i * 4, 6, 3, c); t.r(13, 11 + i * 4, 18 + i * 5 % 12, 1, '#57524a')
    t.r(36, 9, 5, 22, '#b3a88e'); t.save('block/mall_guide')
    for n, c in (('cloth_a', '#3d5a8a'), ('cloth_b', '#8a3f38'), ('cloth_c', '#8f8256'), ('cloth_d', '#55694c'), ('cloth_e', '#a9a296'), ('mannequin', '#b9b4aa'), ('esc_rubber', '#2b2c30'), ('esc_side', '#8f9496')):
        t = Tex(16, c=c); t.r(0, 0, 16, 2, lum(c, .16)); t.r(4, 2, 3, 14, lum(c, -.12)); t.r(11, 2, 2, 14, lum(c, -.18)); t.r(0, 14, 16, 2, lum(c, -.2)); t.save(f'block/m_{n}')


def erosion_lines(t, *L):
    for l in L: t.d.line(l, fill=rgb('#35322e'))


def blocks_():
    for n, ko in (('mall_wall', '백화점 벽'), ('mall_wall_b', '물이 스민 백화점 벽'), ('mall_wall_c', '마감이 떨어진 벽'), ('mall_fascia', '발코니 석재'), ('mall_fascia_b', '얼룩진 발코니 석재'), ('mall_fascia_c', '부서진 발코니 석재'),
                  ('mall_floor', '백화점 바닥'), ('mall_floor_b', '금 간 백화점 바닥'), ('mall_floor_c', '깨진 백화점 바닥'), ('mall_floor_d', '어두운 백화점 바닥'), ('mall_stone', '백화점 외벽'), ('mall_stone_b', '얼룩진 백화점 외벽'), ('mall_base', '외벽 밑단')): cube(n, ko, spin=n in ('mall_floor_b', 'mall_floor_c'))
    # 난간: 앞(-z) 가장자리. 유리는 아래 틀에 물려 있고 손잡이는 쇠
    for k, ko, g, diag in (('mall_rail', '유리 난간', 'metro_glass', 0), ('mall_rail_b', '깨진 유리 난간', 'glass_broken', 0), ('mall_rail_d', '꺾인 유리 난간', 'metro_glass', 1), ('mall_rail_db', '꺾인 유리 난간', 'glass_broken', 1)):
        m = Model('m_iron'); R = ry(45) if diag else None; o = (8, 8, 8) if diag else None; z = 7.2 if diag else 1; a, b = (-3.4, 19.4) if diag else (0, 16)
        m.box(a, 0, z, b, 2, z + 1.6, 'm_iron_d', R=R, o=o); m.box(a, 14.2, z - .4, b, 16, z + 2, 'iron_rust', R=R, o=o); m.box(a + .6, 2, z + .6, b - .6, 14.2, z + .9, g, uv=[0, 0, 16, 16], faces=('north', 'south'), R=R, o=o)
        for x in ((a, b - 1.2) if not diag else (a, 7.4, b - 1.2)): m.box(x, 0, z, x + 1.2, 14.4, z + 1.4, 'm_iron', R=R, o=o)
        prop(k, ko, m, [(0, 0, 0, 16, 16, 4)] if not diag else [(0, 0, 0, 8, 16, 8), (4, 0, 4, 12, 16, 12), (8, 0, 8, 16, 16, 16)])
    for k, tx in (('mall_shutter', 'mall_slat'), ('mall_shutter_b', 'mall_slat_b')): m = Model(tx); m.box(0, 0, 5, 16, 16, 7, tx, uv={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}); prop(k, '내려온 매장 셔터', m, [(0, 0, 5, 16, 16, 7)])
    m = Model('m_iron')      # 드나드는 문을 막은 셔터. 안내문이 붙어 있다
    for i in range(9): x, y = i % 3 * 16 - 16, i // 3 * 16 - 16; m.box(x, y, 6, x + 16, y + 16, 7.8, 'mall_slat_b' if i in (1, 5, 6) else 'mall_slat', uv=[0, 0, 16, 16])
    for x in (-16, 30): m.box(x, -16, 5, x + 2, 32, 9.4, 'm_iron_d')
    m.box(-9, 1, 5.7, 25, 12, 6, 'mall_notice', uv=[0, 0, 16, 16], faces=('north',), emit=4); prop('mall_gate', '닫힌 출입문', m, [(-16, -16, 5, 32, 32, 10)])
    m = Model('m_iron')      # 반쯤 말려 올라간 셔터
    m.box(0, 9, 5, 16, 16, 7, 'mall_slat_b', uv=[0, 0, 16, 7]); m.box(0, 8, 4.6, 16, 9.4, 7.4, 'm_iron_d'); prop('mall_shutter_up', '올라가다 멈춘 셔터', m, [(0, 8, 5, 16, 16, 7)])
    for k, ko, _ in SHOPS: m = Model('m_iron'); m.box(-16, 1, 1, 32, 13, 5, 'm_iron_d'); m.box(-15.5, 1.4, .9, 31.5, 12.6, 1, f'mall_sign_{k}', uv=[0, 0, 16, 16], faces=('north',), emit=3); prop(f'mall_sign_{k}', f'{ko} 간판', m, [], light=2, solid=False)
    m = Model('m_iron'); m.box(-16, 1, 6, 32, 11, 6.4, 'mall_event', uv=[0, 0, 16, 16], faces=('north', 'south'), emit=3); m.box(-16, 11, 5.8, 32, 12, 6.6, 'm_iron_d'); [m.box(x, 12, 6, x + .6, 24, 6.4, 'm_iron_d') for x in (-12, 27)]; prop('mall_event', '행사장 현수막', m, [], solid=False)
    m = Model('m_iron')
    for x in (-6, 21): m.box(x, 13, 7.5, x + 1, 24, 8.5, 'm_iron')
    m.box(-9, 2, 6.8, 25, 13, 9.2, 'm_iron_d')
    for f, z in (('north', 6.7), ('south', 9.2)): m.box(-8.4, 2.6, z, 24.4, 12.4, z + .1, 'mall_exit', uv=[0, 0, 16, 16], faces=(f,), emit=15)
    prop('mall_exit', '비상구 표시등', m, [], light=12, solid=False)
    m = Model('m_iron'); m.box(-16, -16, 13, 32, 32, 13.2, 'mall_name', uv=[0, 0, 16, 16], faces=('north',), emit=2)
    # 마네킹 둘: 셔츠를 입은 것, 팔이 떨어진 것
    for k, cl, arm in (('mall_dummy_a', 'm_cloth_e', 1), ('mall_dummy_b', 'm_cloth_b', 0)):
        m = Model('m_mannequin'); m.box(4, 0, 4, 12, 1, 12, 'm_iron_d'); m.box(7.5, 1, 7.5, 8.5, 12, 8.5, 'm_iron'); m.box(5, 9, 6.2, 11, 13, 9.8, 'm_mannequin'); m.box(4.4, 12, 5.8, 11.6, 23, 10.2, cl); m.box(7.1, 23, 7.1, 8.9, 24.6, 8.9, 'm_mannequin'); m.box(6, 24.4, 5.8, 10, 29.4, 9.8, 'm_mannequin')
        m.box(2.6, 12, 6.8, 4.4, 22.6, 9.2, cl, R=rz(-7), o=(4, 22, 8))
        if arm: m.box(11.6, 12, 6.8, 13.4, 22.6, 9.2, cl, R=rz(7), o=(12, 22, 8)); m.box(11.9, 9.4, 7, 13.1, 12.2, 9, 'm_mannequin', R=rz(7), o=(12, 22, 8))
        prop(k, '마네킹', m, [(4, 0, 4, 12, 29, 12)])
    for k, C in (('mall_rack_a', 'abcae'), ('mall_rack_b', 'edcbd')):      # 옷걸이대
        m = Model('m_iron')
        for x in (-8, 23): m.box(x, 0, 7.4, x + 1, 23, 8.4, 'm_iron'); m.box(x - .5, 0, 3, x + 1.5, 1.2, 13, 'm_iron_d')
        m.box(-8, 22, 7.4, 24, 23, 8.4, 'm_iron')
        for i in range(10):
            x = -6 + i * 2.9 + (1.4 if i in (4, 7) else 0); L = (13, 11, 14, 12, 15)[i % 5]; m.box(x, 21 - L, 3.4, x + 1.5, 21, 12.4, 'm_cloth_' + C[i % 5], R=ry((6, -9, 3, 11, -5)[i % 5]))
            m.box(x + .5, 21, 7.6, x + 1, 22.4, 8.2, 'm_iron_d')
        prop(k, '옷걸이대', m, [(-8, 0, 4, 24, 23, 12)])
    m = Model('m_wood'); m.box(-8, 0, 2, 24, 8, 14, 'm_wood'); m.box(-7.4, 8, 2.6, 23.4, 15, 13.4, 'glass_broken', uv=[0, 0, 16, 16], faces=('north', 'south', 'east', 'west')); m.box(-8, 15, 2, 24, 16, 14, 'm_iron_d')
    for x in (-8, 7.4, 23): m.box(x, 8, 2, x + 1, 15, 3, 'm_iron')
    prop('mall_case', '진열대', m, [(-8, 0, 2, 24, 16, 14)])
    m = Model('m_iron_d'); m.box(2, 0, 6, 14, 2, 10, 'm_iron_d'); m.box(-2, 2, 7, 18, 30, 9, 'm_iron_d'); m.box(-1.4, 3, 6.9, 17.4, 29, 7, 'mall_guide', uv=[0, 0, 16, 16], faces=('north',), emit=4); prop('mall_guide', '층별 안내판', m, [(-2, 0, 6, 18, 30, 10)], light=3)
    m = Model('m_iron'); m.box(-1, -16, 12, 17, 32, 12.6, 'mall_banner', uv=[0, 0, 16, 16], faces=('north',)); m.box(-1, 31, 11.6, 17, 32, 13, 'm_iron_d'); prop('mall_banner', '폐점 현수막', m, [], solid=False)
    # 배전반: 꺼진 것과 켜진 것
    for k, on in (('mall_power', 0), ('mall_power_on', 1)):
        m = Model('m_iron'); m.box(-2, 0, 6, 18, 30, 16, 'm_iron'); m.box(-1, 2, 5.5, 7.6, 28, 6, 'iron_rust'); m.box(8.4, 2, 5.5, 17, 28, 6, 'm_iron_d'); m.box(-2, 30, 5, 18, 32, 16, 'm_iron_d')
        for i in range(3): m.box(10 + i * 2.2, 20, 5, 11.4 + i * 2.2, 24, 5.6, 'g_green' if on else 'g_red_off', emit=15 * on)
        m.box(11.6, 9, 4.2, 13.8, 11, 5.6, 'm_bronze'); m.box(12, 11, 3.2, 13.4, 17, 4.6, 'm_red', R=rx(-38 if on else 42), o=(12.7, 10.6, 4.4)); m.box(1, 18, 5.2, 5.6, 24, 5.6, 'hazard', faces=('north',))
        prop(k, '비상 배전반', m, [(-2, 0, 6, 18, 32, 16)], light=11 if on else 3)


# ---------------------------------------------------------------- 메시

def paint(mat, w, h, r, phase, **o):
    """쇠, 콘크리트, 유리, 고무. 결정은 몬스터와 같은 붓을 쓴다."""
    if mat == 'crystal': return mobs.painter(mat, w, h, r, phase, **o)
    if mat == 'name':
        im = Image.open(f'{ASSETS}/textures/block/mall_name.png').convert('RGBA').resize((w, h), Image.NEAREST); return im, Image.new('RGBA', (w, h))
    C = dict(steel='#8b9092', dark='#33363a', rubber='#26272a', step='#5f6366', stone='#a9a498', soffit='#6a665e', rust=RUST[1], rustd=RUST[0], glass=None)[mat]
    b, g = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h)); d = Pen(b)
    if mat == 'glass':
        d.rectangle((0, 0, w - 1, h - 1), fill=(150, 190, 194, 46)); e = (214, 236, 236, 120)
        for k in range(0, w, 30): d.line([(k, h), (k + h, 0)], fill=(200, 226, 228, 62), width=5)
        if o.get('broken'):
            x = w * o['broken']; p = [(x - 26, 0), (x - 14, h * .45), (x - 20, h), (x + 22, h), (x + 13, h * .6), (x + 24, h * .3), (x + 16, 0)]; d.polygon(p, fill=(0, 0, 0, 0)); d.line(p[:3], fill=e); d.line(p[3:], fill=e)
            for q in ((x - 14, h * .45, x - 34, h * .3), (x + 13, h * .6, x + 30, h * .8)): d.line(q, fill=e)
        return b, g
    c = rgb(C); d.rectangle((0, 0, w - 1, h - 1), fill=c); d.rectangle((0, 0, w - 1, 0), fill=lum(c, .2)); d.rectangle((0, h - 1, w - 1, h - 1), fill=lum(c, -.3)); d.rectangle((0, 0, 0, h - 1), fill=lum(c, .08))
    if mat == 'step':
        for x in range(1, w, 3): d.rectangle((x, 0, x, h - 1), fill=lum(c, -.34))
        d.rectangle((0, 0, w - 1, 0), fill=rgb('#b08c35'))
    elif mat in ('stone', 'soffit') and w * h > 60:
        cluster(d, w, h, lum(c, -.1), r, max(1, w * h // 420)); cluster(d, w, h, lum(c, .07), r, max(1, w * h // 600))
        for _ in range(max(1, w // 70)):      # 녹물 자국
            x = r.randrange(w); q = r.randint(3, 6); d.rectangle((x, 0, x + q, int(h * r.uniform(.4, .9))), fill=mix(c, rgb('#6e5437'), .35)); d.rectangle((x + 1, 0, x + q - 2, int(h * r.uniform(.5, 1))), fill=mix(c, rgb('#6e4a2c'), .55))
        for _ in range(w * h // 1500 + 1): d.line(crack(w, h, r), fill=lum(c, -.5))
    elif mat in ('steel', 'rust') and w * h > 40: cluster(d, w, h, rgb(RUST[1]) if mat == 'steel' else lum(c, -.18), r, max(1, w * h // 700))
    return b, g


def escalator(name, hurt):
    """두 칸 폭, 열두 칸을 가서 여섯 칸 오른다. 원점은 아래 발판의 바닥 가운데, 오르는 쪽은 -z. hurt: 옆판이 떨어져 나간 구간들."""
    m = Mesh(name, 40 + len(hurt) + (7 if hurt and hurt[0][0] > 90 else 0)); m.bone('root', (0, 0, 0)); L, H, W = 192, 96, 17; a = math.atan2(H, L)
    y = lambda z: np.clip(-z - 0, 0, L) * H / L
    for s in range(24): z = -s * 8; m.box('root', (0, s * 4 + 2, z - 4), (28, 4.6, 8.3), 'step', skip='bottom left right')
    m.box('root', (0, -.4, 12), (30, 1.4, 24), 'dark', skip='bottom'); m.box('root', (0, H - .4, -L - 12), (30, 1.4, 24), 'dark', skip='bottom')
    cut = lambda z: any(p < -z < q for p, q in hurt)
    for s in (-1, 1):
        x0, x1 = s * 14.4, s * 21; lo, hi = min(x0, x1), max(x0, x1)
        for k in range(12):      # 옆판 한 토막 = 한 칸
            z0, z1 = -k * 16, -k * 16 - 16; t0, t1 = y(z0) + 9, y(z1) + 9; d0, d1 = y(z0) - 15, y(z1) - 15
            if cut((z0 + z1) / 2):      # 떨어져 나간 자리에는 안쪽 트러스만 남는다
                for u, v in (((z0, d0 + 3), (z1, t1 - 3)), ((z0, t0 - 3), (z1, d1 + 3))): m.limb('root', (s * 17, u[1], u[0]), (s * 17, v[1], v[0]), (2.2, 2.2), (2.2, 2.2), 'rust')
                for q in (d0 + 1.4, t0 - 1.4): m.limb('root', (s * 17, q, z0), (s * 17, q + 8, z1), (2.6, 2.6), (2.6, 2.6), 'rustd')
                continue
            m.hexa('root', [(hi, d0, z0), (lo, d0, z0), (lo, d1, z1), (hi, d1, z1), (hi, t0, z0), (lo, t0, z0), (lo, t1, z1), (hi, t1, z1)], 'stone', skip=('' if cut((z0 + z1) / 2 + 16) or k == 0 else 'front ') + ('' if cut((z0 + z1) / 2 - 16) or k == 11 else 'back'))
        # 유리 옆판과 손잡이
        g = s * 16.6; E = [(20, 9), (0, 9), (-L, H + 9), (-L - 20, H + 9)]
        for i, ((za, ya), (zb, yb)) in enumerate(zip(E, E[1:])):
            n = 4 if i == 1 else 1
            for j in range(n):
                p, q = (za + (zb - za) * j / n, ya + (yb - ya) * j / n), (za + (zb - za) * (j + 1) / n, ya + (yb - ya) * (j + 1) / n); o = {'broken': (.35, .7, .5, .3)[(j + len(hurt)) % 4]} if (j + len(hurt)) % 3 != 1 or n == 1 else {}
                for f in (0, 1): A = [(g, p[1] + 20, p[0]), (g, p[1], p[0]), (g, q[1], q[0]), (g, q[1] + 20, q[0])]; m.quad('root', A if f else [A[3], A[2], A[1], A[0]], 'glass', **o)
                m.limb('root', (g, p[1] - .5, p[0]), (g, p[1] + 21, p[0]), (1.4, 1.8), (1.4, 1.8), 'steel')
            m.limb('root', (g, ya + 21, za), (g, yb + 21, zb), (4, 3.2), (4, 3.2), 'rubber')
        for z, yy, e in ((20, 9, 1), (-L - 20, H + 9, -1)): m.box('root', (g, yy + 10, z + e * 1.6), (4, 24, 3.2), 'rubber'); m.box('root', (s * 17.6, yy - 5, z - e * 10), (6.6, 9, 20), 'stone')
    for k in range(12):      # 밑면
        z0, z1 = -k * 16, -k * 16 - 16; d0, d1 = y(z0) - 15, y(z1) - 15
        if not cut((z0 + z1) / 2): m.quad('root', [(21, d0, z0), (21, d1, z1), (-21, d1, z1), (-21, d0, z0)], 'soffit')
    for b in m.faces: b['p'] = [q + (0, 0, -8) for q in b['p']]      # 아래 발판 칸의 가운데에 놓는다
    return m


def truss():
    """무너진 천창의 철골. 원점은 구멍 가운데, 폭 22 깊이 20칸."""
    m = Mesh('mall_truss', 77); m.bone('root', (0, 0, 0)); X, Z = 176, 160
    bar = lambda a, b, t=5, mat='rustd': m.limb('root', a, b, (t, t), (t, t), mat)
    for x, lo, hi in ((-132, -Z, 60), (-88, -Z, -40), (-44, -Z, Z), (0, -90, Z), (44, -Z, 20), (88, 30, Z), (132, -Z, Z)): bar((x, 0, lo), (x, 0 if abs(hi) == Z else -14, hi))
    for z, lo, hi in ((-120, -X, 30), (-80, -X, -60), (-40, -60, X), (0, -X, 10), (40, 30, X), (80, -X, X), (120, 60, X)): bar((lo, 2, z), (hi, 2 if abs(hi) == X else -12, z), 4, 'rust')
    for a, b in (((-132, 0, 60), (-112, -52, 84)), ((44, -12, 20), (66, -60, 2)), ((0, 0, -90), (-20, -44, -110)), ((88, 0, 30), (74, -40, 14))): bar(a, b, 4, 'rust')
    r = random.Random(5)
    for cx, cz, br in ((-110, -140, .4), (-66, -140, 0), (-110, -100, .6), (-22, -60, .5), (22, -60, 0), (110, 100, 0), (110, 140, .4), (66, 100, .6), (-110, 20, .3)):
        for f in (0, 1): A = [(cx + 20, 3.5, cz - 18), (cx - 20, 3.5, cz - 18), (cx - 20, 3.5, cz + 18), (cx + 20, 3.5, cz + 18)]; m.quad('root', A if f else A[::-1], 'glass', **({'broken': br} if br else {}))
    return m


def name():
    m = Mesh('mall_name', 3); m.bone('root', (0, 0, 0)); m.quad('root', [(120, 48, -1), (120, 0, -1), (-120, 0, -1), (-120, 48, -1)], 'name', size=(240, 48)); return m


def spires():
    """시안의 사람 키 두세 배짜리 결정 무더기."""
    return [erosion.crystals('crystal_spire', 21, (0, -4, 0), [((0, 0, 0), (.1, 1, .04), 92, 12), ((-17, 0, 2), (-.34, 1, .1), 62, 9), ((16, 0, -3), (.46, 1, -.14), 54, 8.5), ((4, 0, -15), (.12, 1, -.6), 40, 7), ((-8, 0, 15), (-.2, 1, .6), 36, 6.5), ((27, 0, 3), (.95, .8, .1), 30, 5.5), ((-29, 0, -4), (-1, .8, -.2), 28, 5)]),
            erosion.crystals('crystal_drop', 22, (0, 18, 0), [((0, 0, 0), (.06, -1, .03), 78, 10.5), ((-14, 0, 2), (-.42, -1, .1), 52, 8), ((14, 0, -3), (.5, -1, -.1), 56, 8), ((2, 0, -13), (.1, -1, -.6), 42, 7), ((-6, 0, 13), (-.2, -1, .6), 38, 6.5), ((24, 0, 4), (1, -.7, .15), 34, 5.5), ((-24, 0, -3), (-1, -.7, -.15), 36, 5.5)])]


ESC = (('mall_esc_a', ((32, 72), (120, 150))), ('mall_esc_b', ((60, 110),)), ('mall_esc_c', ((20, 50), (84, 100), (140, 176))))


def make(preview=None):
    textures(); blocks_(); M = [(escalator(n, h), '멈춘 에스컬레이터', 1024) for n, h in ESC] + [(truss(), '무너진 천창 철골', 512), (name(), f'{NAME} 간판', 256)]
    for m, ko, W in M: m.paint(paint, W=W); m.export(); os.remove(f'{ASSETS}/textures/mob/{m.name}_glow.png')
    S = [(m, '솟은 거대 결정' if m.name == 'crystal_spire' else '매달린 거대 결정') for m in spires()]
    for m, _ in S: m.paint(erosion.painter, W=256); m.export()
    for m, ko in [(a, b) for a, b, _ in M] + S:
        if preview:
            for y in ((25, 205) if 'esc' in m.name else (35,)): m.preview(f'{preview}/{m.name}{y if y == 205 else ""}.png', yaw=y + (40 if 'esc' in m.name else 0), pitch=14)
        c = 'crystal' in m.name; prop(m.name, ko, Model('mall_wall'), [(0, 0, 0, 16, 16, 16)] if m.name == 'crystal_spire' else [], light=14 if c else 0, solid=m.name == 'crystal_spire'); blocks[m.name]['mesh'] = True; item_def(m.name, 'rift:item/crystal')


if __name__ == '__main__':
    import sys; make(sys.argv[1])

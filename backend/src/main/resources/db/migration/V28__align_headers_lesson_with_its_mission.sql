UPDATE theory_lessons
SET related_mission_id = (SELECT id FROM missions WHERE slug = 'validar-json-path-requisicao'),
    before_mission = 'Na missão a seguir, monte o JSON completo da requisição, com headers e o campo name dentro do body.',
    before_mission_en = 'In the next mission, build the full request JSON, including headers and the name field inside the body.'
WHERE module_id = (SELECT id FROM learning_modules WHERE slug = 'headers-e-body-json');
